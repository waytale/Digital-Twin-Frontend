package com.dummyapp.service;

import com.dummyapp.model.SimulationResultDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class ChartServiceTest {

    @Test
    public void rejectsComparisonWithUnexpectedNumberOfResults() throws Exception {
        ChartService chartService = new ChartService();
        List<SimulationResultDto> results = List.of(
                new SimulationResultDto(),
                new SimulationResultDto(),
                new SimulationResultDto(),
                new SimulationResultDto()
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> chartService.generateCharts(results)
        );
        assertEquals("Expected 3 simulation results, got 4.", exception.getMessage());
    }
}
