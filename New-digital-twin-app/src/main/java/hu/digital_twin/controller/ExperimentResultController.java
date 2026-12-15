package hu.digital_twin.controller;

import hu.digital_twin.service.experiment.ExperimentResultService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/experiments")
public class ExperimentResultController {
    private final ExperimentResultService resultService;

    public ExperimentResultController(ExperimentResultService resultService) {
        this.resultService = resultService;
    }

    @GetMapping("/{experimentId}/results")
    public Map<String, Object> results(
            @PathVariable("experimentId") String experimentId
    ) {
        return resultService.findForExperiment(experimentId);
    }
}
