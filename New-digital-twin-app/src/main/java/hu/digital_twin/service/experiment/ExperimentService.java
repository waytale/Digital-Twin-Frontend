package hu.digital_twin.service.experiment;

import hu.digital_twin.config.DataSourceConfig;
import hu.digital_twin.context.TenantContext;
import hu.digital_twin.model.Experiment;
import hu.digital_twin.model.ExperimentNameSequence;
import hu.digital_twin.model.ExperimentNameSequenceRepository;
import hu.digital_twin.model.ExperimentRepository;
import hu.digital_twin.model.ExperimentStatus;
import hu.digital_twin.model.GeneratedLoadSampleRepository;
import hu.digital_twin.model.LoadProfile;
import hu.digital_twin.model.PredictionResultRepository;
import hu.digital_twin.model.SimulationRunRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class ExperimentService {
    private final ExperimentRepository experimentRepository;
    private final ExperimentNameSequenceRepository nameSequenceRepository;
    private final DataSourceConfig dataSourceConfig;
    private final SimulationRunRepository simulationRunRepository;
    private final GeneratedLoadSampleRepository sampleRepository;
    private final PredictionResultRepository predictionResultRepository;

    public ExperimentService(
            ExperimentRepository experimentRepository,
            ExperimentNameSequenceRepository nameSequenceRepository,
            DataSourceConfig dataSourceConfig,
            SimulationRunRepository simulationRunRepository,
            GeneratedLoadSampleRepository sampleRepository,
            PredictionResultRepository predictionResultRepository
    ) {
        this.experimentRepository = experimentRepository;
        this.nameSequenceRepository = nameSequenceRepository;
        this.dataSourceConfig = dataSourceConfig;
        this.simulationRunRepository = simulationRunRepository;
        this.sampleRepository = sampleRepository;
        this.predictionResultRepository = predictionResultRepository;
    }

    @Transactional
    public Experiment save(Experiment experiment) {
        dataSourceConfig.createAndRegister(currentTenant());

        List<Experiment> existingExperiments = experimentRepository.findAll();
        initializeDisplayNames(existingExperiments);

        if (experiment.getExperimentId() != null) {
            Optional<Experiment> existing = existingExperiments.stream()
                    .filter(item -> experiment.getExperimentId().equals(item.getExperimentId()))
                    .findFirst();
            if (existing.isPresent()) {
                if (experiment.getDisplayName() == null
                        || experiment.getDisplayName().isBlank()) {
                    experiment.setDisplayName(existing.get().getDisplayName());
                }
                return experimentRepository.save(experiment);
            }
        }

        String baseName = profileTitle(experiment);
        if (baseName != null) {
            assignNewDisplayName(baseName, existingExperiments, experiment);
        }
        return experimentRepository.save(experiment);
    }

    @Transactional
    public List<Experiment> findAll() {
        dataSourceConfig.createAndRegister(currentTenant());
        List<Experiment> experiments = experimentRepository.findAll();
        initializeDisplayNames(experiments);
        return experiments;
    }

    @Transactional(readOnly = true)
    public Experiment findById(String experimentId) {
        dataSourceConfig.createAndRegister(currentTenant());
        return experimentRepository.findById(experimentId).orElse(null);
    }

    @Transactional
    public boolean delete(String experimentId) {
        dataSourceConfig.createAndRegister(currentTenant());
        List<Experiment> experiments = experimentRepository.findAll();
        initializeDisplayNames(experiments);
        Experiment experiment = experiments.stream()
                .filter(item -> experimentId.equals(item.getExperimentId()))
                .findFirst()
                .orElse(null);
        if (experiment == null) {
            return false;
        }
        simulationRunRepository.deleteByExperimentId(experimentId);
        sampleRepository.deleteByExperimentId(experimentId);
        predictionResultRepository.deleteByExperimentId(experimentId);
        experimentRepository.delete(experiment);
        return true;
    }

    private void initializeDisplayNames(List<Experiment> experiments) {
        Map<String, List<Experiment>> experimentsByProfileName = new LinkedHashMap<>();
        for (Experiment experiment : experiments) {
            String profileName = profileTitle(experiment);
            if (profileName != null) {
                experimentsByProfileName
                        .computeIfAbsent(profileName, ignored -> new ArrayList<>())
                        .add(experiment);
            }
        }

        experimentsByProfileName.forEach(this::initializeDisplayNames);
    }

    private void initializeDisplayNames(String profileName, List<Experiment> experiments) {
        experiments.sort(Comparator
                .comparing(Experiment::getCreatedAt, Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparing(Experiment::getExperimentId, Comparator.nullsFirst(Comparator.naturalOrder())));

        Optional<ExperimentNameSequence> storedSequence =
                nameSequenceRepository.findById(profileName);
        Set<Integer> usedNumbers = new HashSet<>();
        experiments.forEach(experiment -> {
            int number = displayNumber(experiment.getDisplayName(), profileName);
            if (number > 0) {
                usedNumbers.add(number);
            }
        });

        int lastNumber = storedSequence.map(ExperimentNameSequence::getLastNumber).orElse(0);
        boolean sequenceChanged = false;
        for (Experiment experiment : experiments) {
            String displayName = experiment.getDisplayName();
            if (displayName == null || displayName.isBlank()) {
                if (experiments.size() == 1 && lastNumber == 0) {
                    experiment.setDisplayName(profileName);
                    lastNumber = 1;
                } else {
                    int number = nextAvailableNumber(usedNumbers, lastNumber + 1);
                    usedNumbers.add(number);
                    lastNumber = Math.max(lastNumber, number);
                    experiment.setDisplayName(profileName + " " + number);
                }
                experimentRepository.save(experiment);
            } else if (displayName.equals(profileName)
                    && (experiments.size() > 1 || lastNumber > 1)) {
                int number = nextAvailableNumber(usedNumbers, 1);
                usedNumbers.add(number);
                lastNumber = Math.max(lastNumber, number);
                experiment.setDisplayName(profileName + " " + number);
                experimentRepository.save(experiment);
            }
        }

        int highestNumber = usedNumbers.stream().mapToInt(Integer::intValue).max().orElse(0);
        lastNumber = Math.max(lastNumber, highestNumber);
        if (storedSequence.isEmpty()) {
            lastNumber = Math.max(lastNumber, 1);
            nameSequenceRepository.save(new ExperimentNameSequence(profileName, lastNumber));
        } else if (lastNumber != storedSequence.get().getLastNumber()) {
            storedSequence.get().setLastNumber(lastNumber);
            nameSequenceRepository.save(storedSequence.get());
        }
    }

    private void assignNewDisplayName(
            String profileName,
            List<Experiment> existingExperiments,
            Experiment experiment
    ) {
        ExperimentNameSequence sequence = nameSequenceRepository.findById(profileName)
                .orElseGet(() -> new ExperimentNameSequence(profileName, 0));
        int lastNumber = sequence.getLastNumber();

        if (lastNumber == 0) {
            experiment.setDisplayName(profileName);
            sequence.setLastNumber(1);
            nameSequenceRepository.save(sequence);
            return;
        }

        existingExperiments.stream()
                .filter(item -> profileName.equals(profileTitle(item)))
                .filter(item -> profileName.equals(item.getDisplayName()))
                .findFirst()
                .ifPresent(firstExperiment -> {
                    firstExperiment.setDisplayName(profileName + " 1");
                    experimentRepository.save(firstExperiment);
                });

        int nextNumber = lastNumber + 1;
        experiment.setDisplayName(profileName + " " + nextNumber);
        sequence.setLastNumber(nextNumber);
        nameSequenceRepository.save(sequence);
    }

    private String profileTitle(Experiment experiment) {
        List<String> names = experiment.getLoadProfiles().stream()
                .map(LoadProfile::getName)
                .filter(name -> name != null && !name.isBlank())
                .map(String::trim)
                .distinct()
                .toList();
        return names.isEmpty() ? null : String.join(", ", names);
    }

    private int displayNumber(String displayName, String profileName) {
        if (displayName == null || !displayName.startsWith(profileName + " ")) {
            return 0;
        }
        try {
            return Integer.parseInt(displayName.substring(profileName.length() + 1));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private int nextAvailableNumber(Set<Integer> usedNumbers, int minimumNumber) {
        int number = minimumNumber;
        while (usedNumbers.contains(number)) {
            number++;
        }
        return number;
    }

    @Transactional
    public void updateStatus(String experimentId, ExperimentStatus status, String errorMessage) {
        if (experimentId == null || experimentId.isBlank()) {
            return;
        }
        dataSourceConfig.createAndRegister(currentTenant());
        Experiment experiment = experimentRepository.findById(experimentId).orElse(null);
        if (experiment == null) {
            return;
        }
        experiment.setStatus(status);
        experiment.setErrorMessage(errorMessage);
        experimentRepository.save(experiment);
    }

    private String currentTenant() {
        String tenantId = TenantContext.getTenantId();
        return tenantId == null || tenantId.isBlank() ? "default" : tenantId;
    }
}
