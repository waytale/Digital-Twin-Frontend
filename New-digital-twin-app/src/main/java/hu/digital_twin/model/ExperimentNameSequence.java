package hu.digital_twin.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "experiment_name_sequence")
public class ExperimentNameSequence {
    @Id
    @Column(name = "profile_name", length = 4000, nullable = false)
    private String profileName;

    @Column(name = "last_number", nullable = false)
    private int lastNumber;

    protected ExperimentNameSequence() {}

    public ExperimentNameSequence(String profileName, int lastNumber) {
        this.profileName = profileName;
        this.lastNumber = lastNumber;
    }

    public String getProfileName() {
        return profileName;
    }

    public int getLastNumber() {
        return lastNumber;
    }

    public void setLastNumber(int lastNumber) {
        this.lastNumber = lastNumber;
    }
}
