package hu.digital_twin.model;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;

@Entity
public class LoadProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    @JsonAlias("id")
    private String profileId;

    @Column(nullable = false)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private String type;

    private int durationSeconds;
    private int samplingSeconds;
    private double startLoad;
    private double endLoad;
    private int spikeCount;
    private int spikeDurationSeconds;
    private double spikeIntensity;
    @ElementCollection
    @CollectionTable(name = "load_profile_spike_start", joinColumns = @JoinColumn(name = "load_profile_id"))
    @Column(name = "start_second")
    private List<Double> spikeStartSeconds = new ArrayList<>();
    private double randomness;
    private double randomMinLoad;
    private double randomMaxLoad = 100;
    private long randomSeed;

    @JsonIgnore
    public Long getDatabaseId() {
        return id;
    }

    @JsonProperty("id")
    public String getProfileId() {
        return profileId;
    }

    @JsonAlias("id")
    public void setProfileId(String profileId) {
        this.profileId = profileId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(int durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public int getSamplingSeconds() {
        return samplingSeconds;
    }

    public void setSamplingSeconds(int samplingSeconds) {
        this.samplingSeconds = samplingSeconds;
    }

    public double getStartLoad() {
        return startLoad;
    }

    public void setStartLoad(double startLoad) {
        this.startLoad = startLoad;
    }

    public double getEndLoad() {
        return endLoad;
    }

    public void setEndLoad(double endLoad) {
        this.endLoad = endLoad;
    }

    public int getSpikeCount() {
        return spikeCount;
    }

    public void setSpikeCount(int spikeCount) {
        this.spikeCount = spikeCount;
    }

    public int getSpikeDurationSeconds() {
        return spikeDurationSeconds;
    }

    public void setSpikeDurationSeconds(int spikeDurationSeconds) {
        this.spikeDurationSeconds = spikeDurationSeconds;
    }

    public double getSpikeIntensity() {
        return spikeIntensity;
    }

    public void setSpikeIntensity(double spikeIntensity) {
        this.spikeIntensity = spikeIntensity;
    }

    public List<Double> getSpikeStartSeconds() {
        return spikeStartSeconds;
    }

    public void setSpikeStartSeconds(List<Double> spikeStartSeconds) {
        this.spikeStartSeconds = spikeStartSeconds == null
                ? new ArrayList<>()
                : spikeStartSeconds;
    }

    public double getRandomness() {
        return randomness;
    }

    public void setRandomness(double randomness) {
        this.randomness = randomness;
    }

    public double getRandomMinLoad() {
        return randomMinLoad;
    }

    public void setRandomMinLoad(double randomMinLoad) {
        this.randomMinLoad = randomMinLoad;
    }

    public double getRandomMaxLoad() {
        return randomMaxLoad;
    }

    public void setRandomMaxLoad(double randomMaxLoad) {
        this.randomMaxLoad = randomMaxLoad;
    }

    public long getRandomSeed() {
        return randomSeed;
    }

    public void setRandomSeed(long randomSeed) {
        this.randomSeed = randomSeed;
    }
}
