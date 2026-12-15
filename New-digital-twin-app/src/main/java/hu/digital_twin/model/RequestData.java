package hu.digital_twin.model;

import jakarta.persistence.*;

import java.util.List;

@Entity
/*@Table(name = "request_data", indexes = {
        @Index(name = "idx_requestType", columnList = "requestType"),
        @Index(name = "idx_vmsCount", columnList = "vmsCount")
})*/
public class RequestData {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String requestType;
    private int vmsCount;
    private String timestamp;
    @Transient
    private int basedOnLast; // in minutes
    @Transient
    private int predictionLength; // in minutes
    @Transient
    private String featureName;
    @Transient
    private double threshold;
    @Transient
    private String modelType;
    @Transient
    private List<LoadProfile> loadProfiles;
    @Transient
    private boolean baselineEnabled = true;
    @Transient
    private boolean predictionWithoutScalingEnabled = true;
    @Transient
    private boolean predictionWithScalingEnabled = true;
    @Transient
    private int physicalMachineCount = 1;
    @Transient
    private String experimentId;
    @Transient
    private double elapsedSeconds;
    @Transient
    private int scenarioDurationSeconds = 60;
    @Transient
    private SimulationConfiguration simulationConfiguration;
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JoinColumn(name = "request_data_id")
    private List<VmData> vmData;

    public String getModelType() {
        return modelType;
    }

    public void setModelType(String modelType) {
        this.modelType = modelType;
    }

    public List<LoadProfile> getLoadProfiles() {
        return loadProfiles;
    }

    public void setLoadProfiles(List<LoadProfile> loadProfiles) {
        this.loadProfiles = loadProfiles;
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

    public void setPredictionWithoutScalingEnabled(boolean value) {
        this.predictionWithoutScalingEnabled = value;
    }

    public boolean isPredictionWithScalingEnabled() {
        return predictionWithScalingEnabled;
    }

    public void setPredictionWithScalingEnabled(boolean value) {
        this.predictionWithScalingEnabled = value;
    }

    public int getPhysicalMachineCount() {
        return physicalMachineCount;
    }

    public void setPhysicalMachineCount(int physicalMachineCount) {
        this.physicalMachineCount = Math.max(1, physicalMachineCount);
    }

    public String getExperimentId() {
        return experimentId;
    }

    public void setExperimentId(String experimentId) {
        this.experimentId = experimentId;
    }

    public double getElapsedSeconds() {
        return elapsedSeconds;
    }

    public void setElapsedSeconds(double elapsedSeconds) {
        this.elapsedSeconds = elapsedSeconds;
    }

    public int getScenarioDurationSeconds() {
        return scenarioDurationSeconds;
    }

    public void setScenarioDurationSeconds(int scenarioDurationSeconds) {
        this.scenarioDurationSeconds = Math.max(1, scenarioDurationSeconds);
    }

    public SimulationConfiguration getSimulationConfiguration() {
        return simulationConfiguration;
    }

    public void setSimulationConfiguration(SimulationConfiguration simulationConfiguration) {
        this.simulationConfiguration = simulationConfiguration;
    }

    public double getThreshold() {
        return threshold;
    }

    public void setThreshold(double threshold) {
        this.threshold = threshold;
    }

    public String getFeatureName() {
        return featureName;
    }

    public void setFeatureName(String featureName) {
        this.featureName = featureName;
    }

    public int getBasedOnLast() {
        return basedOnLast;
    }

    public void setBasedOnLast(int basedOn) {
        this.basedOnLast = basedOn;
    }

    public int getPredictionLength() {
        return predictionLength;
    }

    public void setPredictionLength(int predictionLength) {
        this.predictionLength = predictionLength;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public int getVmsCount() {
        return vmsCount;
    }

    public void setVmsCount(int vmsCount) {
        this.vmsCount = vmsCount;
    }

    public List<VmData> getVmData() {
        return vmData;
    }

    public void setVmData(List<VmData> vmData) {
        this.vmData = vmData;
    }

    public String getRequestType() {
        return requestType;
    }

    public void setRequestType(String requestType) {
        this.requestType = requestType;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("RequestData{")
                .append("id=").append(id)
                .append(", requestType='").append(requestType).append('\'')
                .append(", vmsCount=").append(vmsCount)
                .append(", timestamp=").append(timestamp)
                .append(", vmData=[");

        if (vmData != null) {
            for (int i = 0; i < vmData.size(); i++) {
                sb.append(vmData.get(i));
                if (i < vmData.size() - 1) {
                    sb.append(", ");
                }
            }
        }

        sb.append("]}");
        return sb.toString();
    }
}
