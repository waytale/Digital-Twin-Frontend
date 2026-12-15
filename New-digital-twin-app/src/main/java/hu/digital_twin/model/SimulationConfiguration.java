package hu.digital_twin.model;

import jakarta.persistence.*;

@Entity
public class SimulationConfiguration {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private boolean baselineEnabled = true;
    private boolean predictionWithoutScalingEnabled = true;
    private boolean predictionWithScalingEnabled = true;
    private int physicalMachineCount;

    public Long getId() {
        return id;
    }

    public boolean isBaselineEnabled() {
        return baselineEnabled;
    }

    public void setBaselineEnabled(boolean baselineEnabled) {
        this.baselineEnabled = baselineEnabled;
    }

    public boolean isPredictionWithoutScalingEnabled() {
        return predictionWithoutScalingEnabled;
    }

    public void setPredictionWithoutScalingEnabled(
            boolean predictionWithoutScalingEnabled
    ) {
        this.predictionWithoutScalingEnabled = predictionWithoutScalingEnabled;
    }

    public boolean isPredictionWithScalingEnabled() {
        return predictionWithScalingEnabled;
    }

    public void setPredictionWithScalingEnabled(
            boolean predictionWithScalingEnabled
    ) {
        this.predictionWithScalingEnabled = predictionWithScalingEnabled;
    }

    public int getPhysicalMachineCount() {
        return physicalMachineCount;
    }

    public void setPhysicalMachineCount(int physicalMachineCount) {
        this.physicalMachineCount = physicalMachineCount;
    }
}
