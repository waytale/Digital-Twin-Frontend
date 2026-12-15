package hu.digital_twin.controller;

import hu.digital_twin.exception.PredictionException;
import hu.digital_twin.model.RequestData;
import hu.digital_twin.monitor.CounterService;
import hu.digital_twin.service.io.RequestHandlerService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DigitalTwinControllerPredictionErrorTest {

    @Test
    void returnsPredictionFailureDetails() {
        RequestHandlerService handler = new RequestHandlerService(null, null) {
            @Override
            public Object handleRequest(RequestData requestData) {
                throw new PredictionException("Not enough historical data.");
            }
        };
        DigitalTwinController controller = new DigitalTwinController(
                handler,
                new CounterService()
        );

        ResponseEntity<Object> response = controller.request("""
                {
                  "requestType": "REQUEST PREDICTION",
                  "vmsCount": 1,
                  "vmData": []
                }
                """);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals(
                "Not enough historical data.",
                ((Map<?, ?>) response.getBody()).get("errorMessage")
        );
    }
}
