package com.dummyapp.model;

import java.util.Map;

public class SimulationResultDto {
    private double runtimeMs;
    private double runtimeMinutes;
    private double runtimeHours;
    private double totalIotCostUsd;
    private double totalEnergyConsumptionKwh;
    private double totalMovedDataMb;
    private int totalVmTasksSimulated;
    private int numberOfVmsUtilized;
    private Double averageTaskCompletionTimeMs;
    private Double taskCompletionTimeP95Ms;
    private Integer overdueTaskCount;
    private Double overdueTaskRate;
    private Long taskDeadlineMs;
    private Map<String, Integer> taskCompletionTimeDistributionMs;

    // Getters and Setters
    public double getRuntimeMs() {
        return runtimeMs;
    }

    public void setRuntimeMs(double runtimeMs) {
        this.runtimeMs = runtimeMs;
    }

    public double getRuntimeMinutes() {
        return runtimeMinutes;
    }

    public void setRuntimeMinutes(double runtimeMinutes) {
        this.runtimeMinutes = runtimeMinutes;
    }

    public double getRuntimeHours() {
        return runtimeHours;
    }

    public void setRuntimeHours(double runtimeHours) {
        this.runtimeHours = runtimeHours;
    }

    public double getTotalIotCostUsd() {
        return totalIotCostUsd;
    }

    public void setTotalIotCostUsd(double totalIotCostUsd) {
        this.totalIotCostUsd = totalIotCostUsd;
    }

    public double getTotalEnergyConsumptionKwh() {
        return totalEnergyConsumptionKwh;
    }

    public void setTotalEnergyConsumptionKwh(double totalEnergyConsumptionKwh) {
        this.totalEnergyConsumptionKwh = totalEnergyConsumptionKwh;
    }

    public double getTotalMovedDataMb() {
        return totalMovedDataMb;
    }

    public void setTotalMovedDataMb(double totalMovedDataMb) {
        this.totalMovedDataMb = totalMovedDataMb;
    }

    public int getTotalVmTasksSimulated() {
        return totalVmTasksSimulated;
    }

    public void setTotalVmTasksSimulated(int totalVmTasksSimulated) {
        this.totalVmTasksSimulated = totalVmTasksSimulated;
    }

    public int getNumberOfVmsUtilized() {
        return numberOfVmsUtilized;
    }

    public void setNumberOfVmsUtilized(int numberOfVmsUtilized) {
        this.numberOfVmsUtilized = numberOfVmsUtilized;
    }

    public Double getAverageTaskCompletionTimeMs() {
        return averageTaskCompletionTimeMs;
    }

    public void setAverageTaskCompletionTimeMs(Double averageTaskCompletionTimeMs) {
        this.averageTaskCompletionTimeMs = averageTaskCompletionTimeMs;
    }

    public Double getTaskCompletionTimeP95Ms() {
        return taskCompletionTimeP95Ms;
    }

    public void setTaskCompletionTimeP95Ms(Double taskCompletionTimeP95Ms) {
        this.taskCompletionTimeP95Ms = taskCompletionTimeP95Ms;
    }

    public Integer getOverdueTaskCount() {
        return overdueTaskCount;
    }

    public void setOverdueTaskCount(Integer overdueTaskCount) {
        this.overdueTaskCount = overdueTaskCount;
    }

    public Double getOverdueTaskRate() {
        return overdueTaskRate;
    }

    public void setOverdueTaskRate(Double overdueTaskRate) {
        this.overdueTaskRate = overdueTaskRate;
    }

    public Long getTaskDeadlineMs() {
        return taskDeadlineMs;
    }

    public void setTaskDeadlineMs(Long taskDeadlineMs) {
        this.taskDeadlineMs = taskDeadlineMs;
    }

    public Map<String, Integer> getTaskCompletionTimeDistributionMs() {
        return taskCompletionTimeDistributionMs;
    }

    public void setTaskCompletionTimeDistributionMs(
            Map<String, Integer> taskCompletionTimeDistributionMs
    ) {
        this.taskCompletionTimeDistributionMs = taskCompletionTimeDistributionMs;
    }
}
