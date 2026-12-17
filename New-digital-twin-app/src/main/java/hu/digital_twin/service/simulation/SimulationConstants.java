package hu.digital_twin.service.simulation;

public final class SimulationConstants {
    public static final int SECONDS_PER_READING = 5;
    public static final int SECONDS_PER_MINUTE = 60;
    public static final int READINGS_PER_MINUTE = SECONDS_PER_MINUTE / SECONDS_PER_READING;
    public static final double LOAD_SPLIT_RATIO = 0.5;

    private SimulationConstants() {
        // Utility class
    }

    public static double clampLoadPercent(double loadPercent) {
        if (!Double.isFinite(loadPercent)) {
            throw new IllegalArgumentException("Load percentage must be finite.");
        }
        return Math.max(0.0, Math.min(100.0, loadPercent));
    }

    public static double thresholdToPercent(double threshold) {
        if (!Double.isFinite(threshold)) {
            throw new IllegalArgumentException("Scaling threshold must be finite.");
        }
        double thresholdPercent = threshold <= 1.0 ? threshold * 100.0 : threshold;
        return Math.max(0.0, Math.min(100.0, thresholdPercent));
    }

}
