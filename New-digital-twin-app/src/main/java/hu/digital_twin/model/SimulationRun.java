package hu.digital_twin.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
public class SimulationRun {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column
    private String simulationType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SimulationRunStatus status = SimulationRunStatus.PENDING;

    @Column(nullable = false)
    private LocalDateTime startedAt;

    private LocalDateTime completedAt;

    @Column(length = 4000)
    private String errorMessage;

    private Double runtimeMs;
    private Double totalIotCostUsd;
    private Double totalEnergyConsumptionKwh;
    private Double totalMovedDataMb;
    private Long totalVmTasksSimulated;
    private Integer numberOfVmsUtilized;
    private Double averageTaskCompletionTimeMs;
    @Column(name = "task_completion_time_p95_ms")
    private Double taskCompletionTimeP95Ms;
    private Integer overdueTaskCount;
    private Double overdueTaskRate;
    private Long taskDeadlineMs;
    @Column(length = 4000)
    private String taskCompletionTimeDistributionJson;

    @Column
    private String experimentId;

    public Long getId() {
        return id;
    }

    public String getSimulationType() {
        return simulationType;
    }

    public void setSimulationType(String simulationType) {
        this.simulationType = simulationType;
    }

    public SimulationRunStatus getStatus() {
        return status;
    }

    public void setStatus(SimulationRunStatus status) {
        this.status = status;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Double getRuntimeMs() {
        return runtimeMs;
    }

    public void setRuntimeMs(Double runtimeMs) {
        this.runtimeMs = runtimeMs;
    }

    public Double getTotalIotCostUsd() {
        return totalIotCostUsd;
    }

    public void setTotalIotCostUsd(Double totalIotCostUsd) {
        this.totalIotCostUsd = totalIotCostUsd;
    }

    public Double getTotalEnergyConsumptionKwh() {
        return totalEnergyConsumptionKwh;
    }

    public void setTotalEnergyConsumptionKwh(Double value) {
        this.totalEnergyConsumptionKwh = value;
    }

    public Double getTotalMovedDataMb() {
        return totalMovedDataMb;
    }

    public void setTotalMovedDataMb(Double value) {
        this.totalMovedDataMb = value;
    }

    public Long getTotalVmTasksSimulated() {
        return totalVmTasksSimulated;
    }

    public void setTotalVmTasksSimulated(Long value) {
        this.totalVmTasksSimulated = value;
    }

    public Integer getNumberOfVmsUtilized() {
        return numberOfVmsUtilized;
    }

    public void setNumberOfVmsUtilized(Integer value) {
        this.numberOfVmsUtilized = value;
    }

    public Double getAverageTaskCompletionTimeMs() { return averageTaskCompletionTimeMs; }
    public void setAverageTaskCompletionTimeMs(Double value) { this.averageTaskCompletionTimeMs = value; }
    public Double getTaskCompletionTimeP95Ms() { return taskCompletionTimeP95Ms; }
    public void setTaskCompletionTimeP95Ms(Double value) { this.taskCompletionTimeP95Ms = value; }
    public Integer getOverdueTaskCount() { return overdueTaskCount; }
    public void setOverdueTaskCount(Integer value) { this.overdueTaskCount = value; }
    public Double getOverdueTaskRate() { return overdueTaskRate; }
    public void setOverdueTaskRate(Double value) { this.overdueTaskRate = value; }
    public Long getTaskDeadlineMs() { return taskDeadlineMs; }
    public void setTaskDeadlineMs(Long value) { this.taskDeadlineMs = value; }
    public String getTaskCompletionTimeDistributionJson() { return taskCompletionTimeDistributionJson; }
    public void setTaskCompletionTimeDistributionJson(String value) { this.taskCompletionTimeDistributionJson = value; }

    public String getExperimentId() {
        return experimentId;
    }

    public void setExperimentId(String experimentId) {
        this.experimentId = experimentId;
    }
}
