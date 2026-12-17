package com.dummyapp.controller;

import com.dummyapp.model.SimulationResultDto;
import com.dummyapp.service.ChartService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import com.dummyapp.service.DummyService;

@RestController
@RequestMapping("/dummy")
public class DummyController {

    // Szálbiztos lista a beérkezett szimulációs eredmények tárolására
    private final Object simulationsLock = new Object();
    private final List<SimulationResultDto> storedSimulations = new ArrayList<>();

    // A ChartService, amely a grafikonok és összehasonlító táblák generálásáért felel
    private final ChartService chartService;
    private final DummyService dummyService;

    // Objektummapper JSON feldolgozáshoz, snake_case beállítással
    private final ObjectMapper mapper = new ObjectMapper()
            .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);

    public DummyController(ChartService chartService, DummyService dummyService) {
        this.chartService = chartService;
        this.dummyService = dummyService;
    }

    /**
     * POST végpont, amely JSON adatokat fogad szövegként
     * @param data a JSON formátumú bemenet
     * @return válasz az adat fogadásáról és feldolgozásáról
     */
    @PostMapping("/receiveData")
    public ResponseEntity<String> receiveData(@RequestBody String data) {
        try {
            // Fájlnév generálása az aktuális időbélyeg alapján
            String filename = "received_" + System.currentTimeMillis() + ".json";
            Path path = Paths.get("received_files/" + filename);

            // Könyvtár létrehozása, ha nem létezik
            Files.createDirectories(path.getParent());

            // A beérkezett JSON adat fájlba írása
            Files.writeString(path, data);

            System.out.println(data);

            // JSON feldolgozása SimulationResultDto objektummá
            SimulationResultDto simulation = mapper.readValue(data, SimulationResultDto.class);

            List<SimulationResultDto> comparisonBatch = addAndTakeComparisonBatch(simulation);
            if (comparisonBatch.isEmpty()) {
                return ResponseEntity.ok("Data received. Waiting for more data.");
            }

            // Amint megvan a szükséges adat, elindítja a grafikonok generálását
            chartService.generateCharts(comparisonBatch);

            // Összehasonlító táblakép generálása
            chartService.generateComparisonTableImage(comparisonBatch);

            return ResponseEntity.ok("JSON file saved: " + filename);

        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error while saving: " + e.getMessage());
        }
    }

    List<SimulationResultDto> addAndTakeComparisonBatch(SimulationResultDto simulation) {
        synchronized (simulationsLock) {
            storedSimulations.add(simulation);
            if (storedSimulations.size() < ChartService.REQUIRED_SIMULATION_COUNT) {
                return List.of();
            }

            int batchStart = storedSimulations.size() - ChartService.REQUIRED_SIMULATION_COUNT;
            List<SimulationResultDto> batch = List.copyOf(
                    storedSimulations.subList(batchStart, storedSimulations.size())
            );
            storedSimulations.clear();
            return batch;
        }
    }

    @PostMapping("/generation/start")
    public ResponseEntity<Map<String, Object>> startGeneration(
            @RequestBody JsonNode configuration
    ) {
        try {
            return ResponseEntity.ok(dummyService.startGeneration(configuration));
        } catch (IllegalStateException exception) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", exception.getMessage()));
        }
    }

    @PostMapping("/generation/stop")
    public Map<String, Object> stopGeneration() {
        return dummyService.stopGeneration();
    }

    @GetMapping("/generation/status")
    public Map<String, Object> generationStatus() {
        return dummyService.getGenerationStatus();
    }
}
