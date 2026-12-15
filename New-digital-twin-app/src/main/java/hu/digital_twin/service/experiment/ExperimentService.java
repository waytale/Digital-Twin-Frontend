package hu.digital_twin.service.experiment;

import hu.digital_twin.config.DataSourceConfig;
import hu.digital_twin.context.TenantContext;
import hu.digital_twin.model.Experiment;
import hu.digital_twin.model.ExperimentRepository;
import hu.digital_twin.model.ExperimentStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ExperimentService {
    private final ExperimentRepository experimentRepository;
    private final DataSourceConfig dataSourceConfig;

    public ExperimentService(
            ExperimentRepository experimentRepository,
            DataSourceConfig dataSourceConfig
    ) {
        this.experimentRepository = experimentRepository;
        this.dataSourceConfig = dataSourceConfig;
    }

    @Transactional
    public Experiment save(Experiment experiment) {
        dataSourceConfig.createAndRegister(currentTenant());
        return experimentRepository.save(experiment);
    }

    @Transactional(readOnly = true)
    public List<Experiment> findAll() {
        dataSourceConfig.createAndRegister(currentTenant());
        return experimentRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Experiment findById(String experimentId) {
        dataSourceConfig.createAndRegister(currentTenant());
        return experimentRepository.findById(experimentId).orElse(null);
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
