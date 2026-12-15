package hu.digital_twin.model;

import jakarta.persistence.*;

@Entity
public class ExperimentVm {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private int cpuCores;
    private long memoryMb;
    private double computeCapacity;
    private long seed;
    private double bandwidthKbps;
    private double latencyMs;
    private double packetLossPercent;
    private double requestRatePerSecond;

    private String loadProfileId;

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getCpuCores() {
        return cpuCores;
    }

    public void setCpuCores(int cpuCores) {
        this.cpuCores = cpuCores;
    }

    public long getMemoryMb() {
        return memoryMb;
    }

    public void setMemoryMb(long memoryMb) {
        this.memoryMb = memoryMb;
    }

    public double getComputeCapacity() {
        return computeCapacity;
    }

    public void setComputeCapacity(double computeCapacity) {
        this.computeCapacity = computeCapacity;
    }

    public long getSeed() {
        return seed;
    }

    public void setSeed(long seed) {
        this.seed = seed;
    }

    public double getBandwidthKbps() {
        return bandwidthKbps;
    }

    public void setBandwidthKbps(double bandwidthKbps) {
        this.bandwidthKbps = bandwidthKbps;
    }

    public double getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(double latencyMs) {
        this.latencyMs = latencyMs;
    }

    public double getPacketLossPercent() {
        return packetLossPercent;
    }

    public void setPacketLossPercent(double packetLossPercent) {
        this.packetLossPercent = packetLossPercent;
    }

    public double getRequestRatePerSecond() {
        return requestRatePerSecond;
    }

    public void setRequestRatePerSecond(double requestRatePerSecond) {
        this.requestRatePerSecond = requestRatePerSecond;
    }

    public String getLoadProfileId() {
        return loadProfileId;
    }

    public void setLoadProfileId(String loadProfileId) {
        this.loadProfileId = loadProfileId;
    }
}
