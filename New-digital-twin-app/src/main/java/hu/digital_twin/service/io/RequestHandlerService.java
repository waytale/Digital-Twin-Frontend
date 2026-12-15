package hu.digital_twin.service.io;

import hu.digital_twin.exception.SimulationException;
import hu.digital_twin.model.RequestData;
import hu.digital_twin.service.simulation.SimulationHandlerService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * A beérkező szimulációs kérések feldolgozásáért felelős szolgáltatás.
 */
@Service
public class RequestHandlerService {

    private final RequestDataService requestDataService;
    private final SimulationHandlerService simulationHandlerService;

    public RequestHandlerService(RequestDataService requestDataService,
                                 SimulationHandlerService simulationHandlerService) {
        this.requestDataService = requestDataService;
        this.simulationHandlerService = simulationHandlerService;
    }

    /**
     * A beérkező kérés feldolgozása a típus alapján.
     *
     * @param requestData a kérés tartalma
     * @throws SimulationException ha a predikciós szimuláció során hiba történik
     */
    public Object handleRequest(RequestData requestData) throws SimulationException {
        String requestType = requestData.getRequestType().toUpperCase();

        switch (requestType) {
            case "UPDATE":
                // Mentés az adatbázisba
                requestDataService.createRequestData(requestData);
                return Map.of("status", "ACCEPTED", "requestType", "UPDATE");

            case "REQUEST PREDICTION":
                // Szimuláció futtatása predikcióval
                Map<String, List<Double>> prediction = simulationHandlerService.handlePrediction(requestData);
                return Map.of(
                        "status", "COMPLETED",
                        "requestType", "REQUEST PREDICTION",
                        "prediction", prediction,
                        "scalingRecommendations",
                        simulationHandlerService.getScalingRecommendations(requestData, prediction)
                );

            case "REQUEST FUTURE BEHAVIOUR":
                // Jövőbeli viselkedés lekérdezése (pl. energiafogyasztás, skálázás)
                Map<String, Object> futureResults = simulationHandlerService.sendFutureBehaviour(requestData);
                Object recommendations = futureResults.remove("scalingRecommendations");
                return Map.of(
                        "status", "COMPLETED",
                        "requestType", "REQUEST FUTURE BEHAVIOUR",
                        "simulations", futureResults,
                        "scalingRecommendations",
                        recommendations
                );

            default:
                throw new IllegalArgumentException("Unknown request type: " + requestType);
        }
    }
}
