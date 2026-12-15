package hu.digital_twin.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
public class PredictionResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String experimentId;

    @Column(nullable = false)
    private String modelType;

    @Column(length = 100000, nullable = false)
    private String predictionJson;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public String getExperimentId() { return experimentId; }
    public void setExperimentId(String experimentId) { this.experimentId = experimentId; }
    public String getModelType() { return modelType; }
    public void setModelType(String modelType) { this.modelType = modelType; }
    public String getPredictionJson() { return predictionJson; }
    public void setPredictionJson(String predictionJson) { this.predictionJson = predictionJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
