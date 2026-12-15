package hu.digital_twin.service.io;

import hu.digital_twin.model.RequestData;
import hu.digital_twin.service.simulation.SimulationHandlerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class RequestHandlerServiceTest {

    private RequestDataService requestDataService;
    private SimulationHandlerService simulationHandlerService;
    private RequestHandlerService requestHandlerService;

    @BeforeEach
    void setUp() {
        requestDataService = mock(RequestDataService.class);
        simulationHandlerService = mock(SimulationHandlerService.class);
        requestHandlerService = new RequestHandlerService(
                requestDataService,
                simulationHandlerService
        );
    }

    @Test
    void acceptsUpdateAndPersistsTheRequest() throws Exception {
        RequestData request = request("UPDATE");

        Object response = requestHandlerService.handleRequest(request);

        assertEquals("ACCEPTED", ((Map<?, ?>) response).get("status"));
        verify(requestDataService).createRequestData(request);
        verifyNoInteractions(simulationHandlerService);
    }

    @Test
    void returnsPredictionForPredictionRequests() throws Exception {
        RequestData request = request("REQUEST PREDICTION");
        Map<String, List<Double>> prediction = Map.of("vm-1", List.of(10.0, 20.0));
        when(simulationHandlerService.handlePrediction(request)).thenReturn(prediction);

        Object response = requestHandlerService.handleRequest(request);

        assertEquals("COMPLETED", ((Map<?, ?>) response).get("status"));
        assertEquals(prediction, ((Map<?, ?>) response).get("prediction"));
        verify(simulationHandlerService).handlePrediction(request);
    }

    @Test
    void returnsConfiguredSimulationResultsForFutureBehaviourRequests() throws Exception {
        RequestData request = request("REQUEST FUTURE BEHAVIOUR");
        Map<String, Object> simulations = Map.of(
                "baseline", Map.of("status", "COMPLETED")
        );
        when(simulationHandlerService.sendFutureBehaviour(request)).thenReturn(simulations);

        Object response = requestHandlerService.handleRequest(request);

        assertEquals("COMPLETED", ((Map<?, ?>) response).get("status"));
        assertEquals(simulations, ((Map<?, ?>) response).get("simulations"));
    }

    @Test
    void rejectsUnknownRequestTypes() {
        RequestData request = request("UNKNOWN");

        assertThrows(
                IllegalArgumentException.class,
                () -> requestHandlerService.handleRequest(request)
        );
    }

    private RequestData request(String requestType) {
        RequestData request = new RequestData();
        request.setRequestType(requestType);
        return request;
    }
}
