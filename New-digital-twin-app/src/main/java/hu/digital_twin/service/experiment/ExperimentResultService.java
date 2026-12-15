package hu.digital_twin.service.experiment;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import hu.digital_twin.config.DataSourceConfig;
import hu.digital_twin.context.TenantContext;
import hu.digital_twin.model.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class ExperimentResultService {
    private final DataSourceConfig dataSourceConfig;
    private final GeneratedLoadSampleRepository sampleRepository;
    private final PredictionResultRepository predictionRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ExperimentResultService(
            DataSourceConfig dataSourceConfig,
            GeneratedLoadSampleRepository sampleRepository,
            PredictionResultRepository predictionRepository
    ) {
        this.dataSourceConfig = dataSourceConfig;
        this.sampleRepository = sampleRepository;
        this.predictionRepository = predictionRepository;
    }

    @Transactional
    public void saveGeneratedSamples(RequestData requestData) {
        if (requestData.getExperimentId() == null || requestData.getExperimentId().isBlank()
                || requestData.getVmData() == null) {
            return;
        }
        dataSourceConfig.createAndRegister(currentTenant());
        double elapsedSeconds = requestData.getElapsedSeconds();
        for (VmData vm : requestData.getVmData()) {
            GeneratedLoadSample sample = new GeneratedLoadSample();
            sample.setExperimentId(requestData.getExperimentId());
            sample.setVmName(vm.getName());
            sample.setTimestamp(requestData.getTimestamp());
            sample.setElapsedSeconds(elapsedSeconds);
            sample.setLoad(vm.getUsage());
            sampleRepository.save(sample);
        }
    }

    @Transactional
    public void savePrediction(String experimentId, String modelType, Map<String, List<Double>> prediction) {
        if (experimentId == null || experimentId.isBlank()) {
            return;
        }
        dataSourceConfig.createAndRegister(currentTenant());
        PredictionResult result = new PredictionResult();
        result.setExperimentId(experimentId);
        result.setModelType(modelType == null || modelType.isBlank() ? "unknown" : modelType);
        try {
            result.setPredictionJson(objectMapper.writeValueAsString(prediction));
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Az előrejelzés nem menthető.", exception);
        }
        result.setCreatedAt(java.time.LocalDateTime.now());
        predictionRepository.save(result);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> findForExperiment(String experimentId) {
        dataSourceConfig.createAndRegister(currentTenant());
        List<Map<String, Object>> samples = sampleRepository
                .findByExperimentIdOrderByElapsedSecondsAscIdAsc(experimentId)
                .stream()
                .map(sample -> Map.<String, Object>of(
                        "vmName", sample.getVmName(),
                        "timestamp", sample.getTimestamp(),
                        "time", sample.getElapsedSeconds(),
                        "load", sample.getLoad()))
                .toList();
        List<Map<String, Object>> predictions = predictionRepository
                .findByExperimentIdOrderByCreatedAtAsc(experimentId)
                .stream()
                .map(result -> {
                    try {
                        Map<String, List<Double>> values = objectMapper.readValue(
                                result.getPredictionJson(),
                                new TypeReference<>() {});
                        return Map.<String, Object>of(
                                "modelType", result.getModelType(),
                                "createdAt", result.getCreatedAt(),
                                "prediction", values);
                    } catch (JsonProcessingException exception) {
                        throw new IllegalStateException("Az előrejelzés nem olvasható.", exception);
                    }
                })
                .toList();
        return Map.of("samples", samples, "predictions", predictions);
    }

    private String currentTenant() {
        String tenant = TenantContext.getTenantId();
        return tenant == null || tenant.isBlank() ? "default" : tenant;
    }
}
