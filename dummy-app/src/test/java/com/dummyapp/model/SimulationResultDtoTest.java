package com.dummyapp.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;

public class SimulationResultDtoTest {
    @Test
    public void deserializesExtendedSnakeCaseMetrics() throws Exception {
        ObjectMapper mapper = new ObjectMapper()
                .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
        String json = """
                {
                  "average_task_completion_time_ms": 125.5,
                  "task_completion_time_p95_ms": 250.0,
                  "overdue_task_count": 2,
                  "overdue_task_rate": 0.1,
                  "task_deadline_ms": 60000,
                  "task_completion_time_distribution_ms": {
                    "0-1000": 18,
                    "over-60000": 2
                  }
                }
                """;

        SimulationResultDto result = mapper.readValue(json, SimulationResultDto.class);

        assertEquals(Double.valueOf(125.5), result.getAverageTaskCompletionTimeMs());
        assertEquals(Double.valueOf(250.0), result.getTaskCompletionTimeP95Ms());
        assertEquals(Integer.valueOf(2), result.getOverdueTaskCount());
        assertEquals(Double.valueOf(0.1), result.getOverdueTaskRate());
        assertEquals(Long.valueOf(60000), result.getTaskDeadlineMs());
        assertEquals(Map.of("0-1000", 18, "over-60000", 2),
                result.getTaskCompletionTimeDistributionMs());
    }
}
