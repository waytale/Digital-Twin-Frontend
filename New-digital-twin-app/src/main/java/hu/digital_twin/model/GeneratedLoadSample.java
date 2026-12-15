package hu.digital_twin.model;

import jakarta.persistence.*;

@Entity
public class GeneratedLoadSample {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String experimentId;

    @Column(nullable = false)
    private String vmName;

    @Column(nullable = false)
    private String timestamp;

    private double elapsedSeconds;
    private double load;

    public Long getId() { return id; }
    public String getExperimentId() { return experimentId; }
    public void setExperimentId(String experimentId) { this.experimentId = experimentId; }
    public String getVmName() { return vmName; }
    public void setVmName(String vmName) { this.vmName = vmName; }
    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
    public double getElapsedSeconds() { return elapsedSeconds; }
    public void setElapsedSeconds(double elapsedSeconds) { this.elapsedSeconds = elapsedSeconds; }
    public double getLoad() { return load; }
    public void setLoad(double load) { this.load = load; }
}
