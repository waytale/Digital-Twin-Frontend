package hu.digital_twin.controller;

import hu.digital_twin.service.simulation.SimulationRunService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/simulation-runs")
public class SimulationRunController {
    private final SimulationRunService simulationRunService;

    public SimulationRunController(SimulationRunService simulationRunService) {
        this.simulationRunService = simulationRunService;
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        return simulationRunService.findAll();
    }

    @GetMapping("/{runId}")
    public ResponseEntity<Map<String, Object>> get(
            @PathVariable("runId") String runId
    ) {
        Map<String, Object> run = simulationRunService.find(runId);
        return run == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(run);
    }

    @GetMapping("/experiment/{experimentId}")
    public List<Map<String, Object>> byExperiment(
            @PathVariable("experimentId") String experimentId
    ) {
        return simulationRunService.findByExperimentId(experimentId);
    }
}
