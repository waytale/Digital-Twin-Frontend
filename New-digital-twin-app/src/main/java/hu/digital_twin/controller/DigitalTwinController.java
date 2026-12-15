package hu.digital_twin.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import hu.digital_twin.exception.PredictionException;
import hu.digital_twin.exception.SimulationException;
import hu.digital_twin.context.TenantContext;
import hu.digital_twin.model.RequestData;
import hu.digital_twin.monitor.CounterService;
import hu.digital_twin.service.io.RequestHandlerService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/simulator") // Az összes endpoint ezen az útvonalon belül lesz
public class DigitalTwinController {

    private final RequestHandlerService requestHandlerService;
    private final CounterService counterService;

    // Konstruktorban injektáljuk a RequestHandlerService-t
    public DigitalTwinController(RequestHandlerService requestHandlerService, CounterService counterService) {
        this.requestHandlerService = requestHandlerService;
        this.counterService = counterService;
    }

    // POST metódus a /simulator/request végponton
    @PostMapping("/request")
    public ResponseEntity<Object> request(@RequestBody String jsonContent) {
        ObjectMapper objectMapper = new ObjectMapper();

        try {
            // A JSON tartalom deszerializálása RequestData objektummá
            RequestData requestData = objectMapper.readValue(jsonContent, RequestData.class);

            // A beérkezett adat kezelése a service rétegben
            counterService.increment();
            Object response = requestHandlerService.handleRequest(requestData);

            // TenantContext törlése, hogy elkerüljük szálkezelési hibákat
            TenantContext.clear();

            return ResponseEntity.ok(response);
        } catch (IOException e) {
            e.printStackTrace();
            TenantContext.clear();
            return ResponseEntity.status(500).body(
                    java.util.Map.of("status", "FAILED", "errorMessage",
                            "Error while processing data.")
            );
        } catch (PredictionException e) {
            TenantContext.clear();
            return ResponseEntity.status(500).body(
                    java.util.Map.of("status", "FAILED", "errorMessage", e.getMessage())
            );
        } catch (SimulationException e) {
            throw new RuntimeException(e);
        }
    }

    @GetMapping("/integrity-check")
    public String checkIntegrity() {
        return String.format("Safe Count: %d", counterService.getSafeCount());
    }

    @GetMapping("/reset")
    public String reset() {
        counterService.reset();
        return "Safe counter reset successfully.";
    }
}
