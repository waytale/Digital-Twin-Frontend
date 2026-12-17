package hu.digital_twin.service.simulation;

import hu.digital_twin.exception.SimulationException;
import hu.digital_twin.model.RequestData;
import hu.digital_twin.service.util.DataSenderService;
import hu.digital_twin.service.prediction.PredictionService;
import hu.digital_twin.service.experiment.ExperimentResultService;
import hu.digital_twin.service.experiment.ExperimentService;
import hu.digital_twin.model.ExperimentStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;

/**
 * A szimulációk kezeléséért felelős szolgáltatás.
 * Koordinálja a predikciók lekérését és az előrejelzett jövőbeli VM viselkedés szimulálását.
 */
@Service
public class SimulationHandlerService {

    private static final Logger LOGGER = LoggerFactory.getLogger(SimulationHandlerService.class);

    private final DataSenderService dataSenderService;
    private final PredictionService predictionService;
    private final SimulationService simulationService;
    private final SimulationRunService simulationRunService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ExperimentResultService experimentResultService;
    private final ScalingRecommendationService scalingRecommendationService;
    private final ExperimentService experimentService;

    /**
     * Konstruktor dependency injection-nel.
     *
     * @param dataSenderService az adatok továbbításáért felelős szolgáltatás
     * @param predictionService a predikciós adatok előállításáért felelős szolgáltatás
     * @param simulationService a szimulációs logikát megvalósító szolgáltatás
     */
    public SimulationHandlerService(DataSenderService dataSenderService,
                                    PredictionService predictionService,
                                    SimulationService simulationService,
                                    SimulationRunService simulationRunService,
                                    ExperimentResultService experimentResultService,
                                    ScalingRecommendationService scalingRecommendationService,
                                    ExperimentService experimentService) {
        this.dataSenderService = dataSenderService;
        this.predictionService = predictionService;
        this.simulationService = simulationService;
        this.simulationRunService = simulationRunService;
        this.experimentResultService = experimentResultService;
        this.scalingRecommendationService = scalingRecommendationService;
        this.experimentService = experimentService;
    }

    /**
     * Elindítja a predikciós folyamatot – gépi tanulási modell segítségével becsli a jövőbeli terhelést.
     *
     * @param requestData a kérésben kapott adatok
     */
    public Map<String, List<Double>> handlePrediction(RequestData requestData) {
        experimentService.updateStatus(
                requestData.getExperimentId(), ExperimentStatus.RUNNING, null);
        try {
            Map<String, List<Double>> predictionData = predictionService.predict(requestData);
            experimentResultService.savePrediction(
                    requestData.getExperimentId(),
                    requestData.getModelType(),
                    predictionData
            );
            experimentService.updateStatus(
                    requestData.getExperimentId(), ExperimentStatus.COMPLETED, null);
            return predictionData;
        } catch (RuntimeException exception) {
            experimentService.updateStatus(
                    requestData.getExperimentId(),
                    ExperimentStatus.FAILED,
                    exception.getMessage());
            throw exception;
        }
    }

    public List<Map<String, Object>> getScalingRecommendations(
            RequestData requestData,
            Map<String, List<Double>> prediction
    ) {
        return scalingRecommendationService.recommend(requestData, prediction);
    }

    /**
     * Elküldi a jövőbeli szimulált VM viselkedésre vonatkozó eredményeket három különböző szimuláció után:
     * - baseline (alap szimuláció, predikció nélkül),
     * - predikció alapú, skálázás nélküli szimuláció,
     * - predikció alapú, skálázást is figyelembe vevő szimuláció.
     *
     * @param requestData az input kérésadatok
     * @throws SimulationException ha bármelyik szimuláció hibába ütközik
     */
    public Map<String, Object> sendFutureBehaviour(RequestData requestData) {
        Map<String, Object> results = new LinkedHashMap<>();
        experimentService.updateStatus(
                requestData.getExperimentId(), ExperimentStatus.RUNNING, null);
        try {
            Map<String, List<Double>> prediction = predictionService.predict(requestData);
            experimentResultService.savePrediction(
                    requestData.getExperimentId(), requestData.getModelType(), prediction);
            results.put("scalingRecommendations",
                    scalingRecommendationService.recommend(requestData, prediction));
            if (requestData.isBaselineEnabled()) {
                runAndSend("baseline", requestData, simulationService::doBaseline, results);
            }
            if (requestData.isPredictionWithoutScalingEnabled()) {
                runAndSend("predictionWithoutScaling", requestData,
                        simulationService::usePredictionWithoutScaling, results);
            }
            if (requestData.isPredictionWithScalingEnabled()) {
                runAndSend("predictionWithScaling", requestData,
                        simulationService::usePredictionWithScaling, results);
            }
            boolean failed = results.values().stream()
                    .filter(Map.class::isInstance)
                    .map(value -> (Map<?, ?>) value)
                    .anyMatch(result -> "FAILED".equals(result.get("status")));
            experimentService.updateStatus(
                    requestData.getExperimentId(),
                    failed ? ExperimentStatus.FAILED : ExperimentStatus.COMPLETED,
                    failed ? "Egy vagy több szimuláció sikertelen." : null);
        } catch (RuntimeException exception) {
            experimentService.updateStatus(
                    requestData.getExperimentId(),
                    ExperimentStatus.FAILED,
                    exception.getMessage());
            throw exception;
        }
        return results;
    }

    private void runAndSend(
            String simulationType,
            RequestData requestData,
            SimulationExecutor executor,
            Map<String, Object> results
    ) {
        String runId = simulationRunService.create(simulationType, requestData.getExperimentId());
        try {
            String jsonResult = executor.execute(requestData);
            Object result = objectMapper.readValue(jsonResult, Object.class);
            results.put(simulationType, Map.of(
                    "runId", runId,
                    "status", "COMPLETED",
                    "result", result
            ));
            simulationRunService.complete(runId, result);
            sendResultToDummyApp(simulationType, jsonResult);
        } catch (Exception exception) {
            simulationRunService.fail(runId, exception);
            results.put(simulationType, Map.of(
                    "runId", runId,
                    "status", "FAILED",
                    "errorMessage", String.valueOf(exception.getMessage())
            ));
        }
    }

    // A kész szimuláció eredménye akkor is érvényes, ha a dummy app nem érhető el
    private void sendResultToDummyApp(String simulationType, String jsonResult) {
        try {
            dataSenderService.sendData(jsonResult, "http://localhost:8082/dummy/receiveData");
        } catch (RestClientException exception) {
            LOGGER.warn("Could not send {} result to the dummy app: {}",
                    simulationType, exception.getMessage());
        }
    }

    @FunctionalInterface
    private interface SimulationExecutor {
        String execute(RequestData requestData) throws SimulationException;
    }
}
