package hu.digital_twin.controller;

import hu.digital_twin.model.Experiment;
import hu.digital_twin.model.ExperimentStatus;
import hu.digital_twin.service.experiment.ExperimentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/experiments")
public class ExperimentController {
    private final ExperimentService experimentService;

    public ExperimentController(ExperimentService experimentService) {
        this.experimentService = experimentService;
    }

    @PostMapping
    public ResponseEntity<Experiment> create(@RequestBody Experiment experiment) {
        if (experiment.getStatus() == null) {
            experiment.setStatus(ExperimentStatus.CONFIGURED);
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(experimentService.save(experiment));
    }

    @GetMapping
    public List<Experiment> list() {
        return experimentService.findAll();
    }

    @GetMapping("/{experimentId}")
    public ResponseEntity<Experiment> get(
            @PathVariable("experimentId") String experimentId
    ) {
        Experiment experiment = experimentService.findById(experimentId);
        return experiment == null
                ? ResponseEntity.notFound().build()
                : ResponseEntity.ok(experiment);
    }

    @DeleteMapping("/{experimentId}")
    public ResponseEntity<Void> delete(
            @PathVariable("experimentId") String experimentId
    ) {
        return experimentService.delete(experimentId)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
