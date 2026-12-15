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
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import com.dummyapp.service.DummyService;

@RestController
@RequestMapping("/dummy")
public class DummyController {

    // Szálbiztos lista a beérkezett szimulációs eredmények tárolására
    private final List<SimulationResultDto> storedSimulations = new CopyOnWriteArrayList<>();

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

            // Az objektum hozzáadása a tárolt listához
            storedSimulations.add(simulation);

            // Ha még nincs meg a szükséges számú adat (3), akkor csak jelezze, hogy vár továbbiakat
            if (storedSimulations.size() < 3) {
                return ResponseEntity.ok("Data received. Waiting for more data.");
            }

            // Amint megvan a szükséges adat, elindítja a grafikonok generálását
            chartService.generateCharts(storedSimulations);

            // Összehasonlító táblakép generálása
            chartService.generateComparisonTableImage(storedSimulations);

            // A tárolt adatok törlése a következő körre
            storedSimulations.clear();

            return ResponseEntity.ok("JSON file saved: " + filename);

        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error while saving: " + e.getMessage());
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
