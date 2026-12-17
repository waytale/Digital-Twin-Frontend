package hu.digital_twin.service.simulation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SimulationConstantsTest {
    @Test
    void clampsPredictedLoadPercentagesToValidRange() {
        assertEquals(50.0, SimulationConstants.clampLoadPercent(50), 0.0001);
        assertEquals(0.0, SimulationConstants.clampLoadPercent(-10), 0.0001);
        assertEquals(100.0, SimulationConstants.clampLoadPercent(110), 0.0001);
    }

    @Test
    void convertsFractionThresholdsToPercentages() {
        assertEquals(80.0, SimulationConstants.thresholdToPercent(0.8), 0.0001);
        assertEquals(80.0, SimulationConstants.thresholdToPercent(80), 0.0001);
    }

    @Test
    void rejectsNonFiniteLoadAndThresholdValues() {
        assertThrows(
                IllegalArgumentException.class,
                () -> SimulationConstants.clampLoadPercent(Double.NaN)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> SimulationConstants.thresholdToPercent(Double.POSITIVE_INFINITY)
        );
    }
}
