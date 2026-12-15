package hu.digital_twin.model;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExperimentRepository
        extends JpaRepository<Experiment, String> {
}
