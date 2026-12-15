package hu.digital_twin.model;

import jakarta.persistence.*;

@Entity
public class PredictionConfiguration {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int basedOnLast;
    private int predictionLength;
    private String modelType;
    private double threshold;
    private String featureName;

    public Long getId() {
        return id;
    }

    public int getBasedOnLast() {
        return basedOnLast;
    }

    public void setBasedOnLast(int basedOnLast) {
        this.basedOnLast = basedOnLast;
    }

    public int getPredictionLength() {
        return predictionLength;
    }

    public void setPredictionLength(int predictionLength) {
        this.predictionLength = predictionLength;
    }

    public String getModelType() {
        return modelType;
    }

    public void setModelType(String modelType) {
        this.modelType = modelType;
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
}
