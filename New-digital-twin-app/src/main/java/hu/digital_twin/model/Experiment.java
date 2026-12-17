package hu.digital_twin.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
public class Experiment {
    @Id
    @Column(length = 36, updatable = false, nullable = false)
    private String experimentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExperimentStatus status = ExperimentStatus.DRAFT;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Column(length = 4000)
    private String errorMessage;

    @Column(length = 4000)
    private String displayName;

    @Column(nullable = false)
    private int scenarioDurationSeconds = 60;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "experiment_id", nullable = false)
    private List<ExperimentVm> virtualMachines = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "experiment_id", nullable = false)
    private List<LoadProfile> loadProfiles = new ArrayList<>();

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, optional = false)
    private PredictionConfiguration predictionConfiguration = new PredictionConfiguration();

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, optional = false)
    private SimulationConfiguration simulationConfiguration = new SimulationConfiguration();

    @Transient
    private List<SimulationRun> simulationRuns = new ArrayList<>();

    @PrePersist
    void onCreate() {
        if (experimentId == null) {
            experimentId = UUID.randomUUID().toString();
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public String getExperimentId() {
        return experimentId;
    }

    public void setExperimentId(String experimentId) {
        this.experimentId = experimentId;
    }

    public ExperimentStatus getStatus() {
        return status;
    }

    public void setStatus(ExperimentStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public int getScenarioDurationSeconds() {
        return scenarioDurationSeconds;
    }

    public void setScenarioDurationSeconds(int scenarioDurationSeconds) {
        this.scenarioDurationSeconds = Math.max(1, scenarioDurationSeconds);
    }

    public List<ExperimentVm> getVirtualMachines() {
        return virtualMachines;
    }

    public void setVirtualMachines(List<ExperimentVm> virtualMachines) {
        this.virtualMachines = virtualMachines == null
                ? new ArrayList<>()
                : virtualMachines;
    }

    public List<LoadProfile> getLoadProfiles() {
        return loadProfiles;
    }

    public void setLoadProfiles(List<LoadProfile> loadProfiles) {
        this.loadProfiles = loadProfiles == null
                ? new ArrayList<>()
                : loadProfiles;
    }

    public PredictionConfiguration getPredictionConfiguration() {
        return predictionConfiguration;
    }

    public void setPredictionConfiguration(
            PredictionConfiguration predictionConfiguration
    ) {
        this.predictionConfiguration = predictionConfiguration;
    }

    public SimulationConfiguration getSimulationConfiguration() {
        return simulationConfiguration;
    }

    public void setSimulationConfiguration(
            SimulationConfiguration simulationConfiguration
    ) {
        this.simulationConfiguration = simulationConfiguration;
    }

    public List<SimulationRun> getSimulationRuns() {
        return simulationRuns;
    }

    public void setSimulationRuns(List<SimulationRun> simulationRuns) {
        this.simulationRuns = simulationRuns == null
                ? new ArrayList<>()
                : simulationRuns;
    }
}
