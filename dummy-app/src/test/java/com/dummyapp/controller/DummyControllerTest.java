package com.dummyapp.controller;

import com.dummyapp.model.SimulationResultDto;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DummyControllerTest {

    @Test
    public void drainsComparisonBatchAndStartsNextBatchCleanly() {
        DummyController controller = new DummyController(null, null);
        SimulationResultDto baseline = new SimulationResultDto();
        SimulationResultDto withoutScaling = new SimulationResultDto();
        SimulationResultDto withScaling = new SimulationResultDto();
        SimulationResultDto nextBaseline = new SimulationResultDto();
        SimulationResultDto nextWithoutScaling = new SimulationResultDto();
        SimulationResultDto nextWithScaling = new SimulationResultDto();

        assertTrue(controller.addAndTakeComparisonBatch(baseline).isEmpty());
        assertTrue(controller.addAndTakeComparisonBatch(withoutScaling).isEmpty());
        List<SimulationResultDto> batch = controller.addAndTakeComparisonBatch(withScaling);

        assertEquals(3, batch.size());
        assertEquals(List.of(baseline, withoutScaling, withScaling), batch);
        assertTrue(controller.addAndTakeComparisonBatch(nextBaseline).isEmpty());
        assertTrue(controller.addAndTakeComparisonBatch(nextWithoutScaling).isEmpty());
        assertEquals(
                List.of(nextBaseline, nextWithoutScaling, nextWithScaling),
                controller.addAndTakeComparisonBatch(nextWithScaling)
        );
    }

    @Test
    public void batchesConcurrentResultsWithoutDuplicates() throws Exception {
        DummyController controller = new DummyController(null, null);
        var executor = Executors.newFixedThreadPool(6);
        try {
            List<SimulationResultDto> results = java.util.stream.IntStream.range(0, 6)
                    .mapToObj(index -> new SimulationResultDto())
                    .toList();
            var futures = executor.invokeAll(
                    results.stream()
                            .<java.util.concurrent.Callable<List<SimulationResultDto>>>map(
                                    result -> () -> controller.addAndTakeComparisonBatch(result)
                            )
                            .toList()
            );
            List<List<SimulationResultDto>> batches = new ArrayList<>();
            for (var future : futures) {
                List<SimulationResultDto> batch = future.get();
                if (!batch.isEmpty()) {
                    batches.add(batch);
                }
            }

            assertEquals(2, batches.size());
            assertEquals(6, batches.stream().mapToInt(List::size).sum());
        } finally {
            executor.shutdownNow();
        }
    }
}
