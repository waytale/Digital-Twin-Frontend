package hu.digital_twin.model;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExperimentNameSequenceRepository
        extends JpaRepository<ExperimentNameSequence, String> {
}
