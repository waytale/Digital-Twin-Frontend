package hu.digital_twin.service.experiment;

import hu.digital_twin.config.DataSourceConfig;
import hu.digital_twin.model.Experiment;
import hu.digital_twin.model.ExperimentNameSequence;
import hu.digital_twin.model.ExperimentNameSequenceRepository;
import hu.digital_twin.model.ExperimentRepository;
import hu.digital_twin.model.ExperimentStatus;
import hu.digital_twin.model.GeneratedLoadSampleRepository;
import hu.digital_twin.model.LoadProfile;
import hu.digital_twin.model.PredictionResultRepository;
import hu.digital_twin.model.SimulationRunRepository;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class ExperimentServiceTest {
    private final ExperimentRepository experimentRepository = mock(ExperimentRepository.class);
    private final ExperimentNameSequenceRepository nameSequenceRepository =
            mock(ExperimentNameSequenceRepository.class);
    private final DataSourceConfig dataSourceConfig = new DataSourceConfig() {
        @Override
        public synchronized DataSource createAndRegister(String tenantId) {
            return null;
        }
    };
    private final SimulationRunRepository simulationRunRepository = mock(SimulationRunRepository.class);
    private final GeneratedLoadSampleRepository sampleRepository = mock(GeneratedLoadSampleRepository.class);
    private final PredictionResultRepository predictionResultRepository = mock(PredictionResultRepository.class);
    private final ExperimentService service = new ExperimentService(
            experimentRepository,
            nameSequenceRepository,
            dataSourceConfig,
            simulationRunRepository,
            sampleRepository,
            predictionResultRepository
    );

    @Test
    void deletesExperimentAndItsStoredResults() {
        Experiment experiment = new Experiment();
        experiment.setExperimentId("experiment-1");
        when(experimentRepository.findAll()).thenReturn(java.util.List.of(experiment));

        assertTrue(service.delete("experiment-1"));

        verify(simulationRunRepository).deleteByExperimentId("experiment-1");
        verify(sampleRepository).deleteByExperimentId("experiment-1");
        verify(predictionResultRepository).deleteByExperimentId("experiment-1");
        verify(experimentRepository).delete(experiment);
    }

    @Test
    void deletesRunningExperiment() {
        Experiment experiment = new Experiment();
        experiment.setExperimentId("experiment-1");
        experiment.setStatus(ExperimentStatus.RUNNING);
        when(experimentRepository.findAll()).thenReturn(java.util.List.of(experiment));

        assertTrue(service.delete("experiment-1"));

        verify(experimentRepository).delete(experiment);
        verify(simulationRunRepository).deleteByExperimentId("experiment-1");
        verify(sampleRepository).deleteByExperimentId("experiment-1");
        verify(predictionResultRepository).deleteByExperimentId("experiment-1");
    }

    @Test
    void assignsNewDuplicateTheNextUnusedNumber() {
        Experiment existingExperiment = experimentWithProfile("experiment-1", "Default profile");
        existingExperiment.setDisplayName("Default profile 1");
        ExperimentNameSequence sequence = new ExperimentNameSequence("Default profile", 2);
        when(experimentRepository.findAll()).thenReturn(java.util.List.of(existingExperiment));
        when(nameSequenceRepository.findById("Default profile"))
                .thenReturn(Optional.of(sequence));
        Experiment newExperiment = experimentWithProfile(null, "Default profile");

        service.save(newExperiment);

        org.junit.jupiter.api.Assertions.assertEquals(
                "Default profile 3",
                newExperiment.getDisplayName()
        );
        org.junit.jupiter.api.Assertions.assertEquals(3, sequence.getLastNumber());
    }

    private Experiment experimentWithProfile(String experimentId, String profileName) {
        Experiment experiment = new Experiment();
        experiment.setExperimentId(experimentId);
        LoadProfile profile = new LoadProfile();
        profile.setName(profileName);
        experiment.setLoadProfiles(java.util.List.of(profile));
        return experiment;
    }
}
