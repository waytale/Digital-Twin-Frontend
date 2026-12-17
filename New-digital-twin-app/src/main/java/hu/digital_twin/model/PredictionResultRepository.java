package hu.digital_twin.model;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PredictionResultRepository extends JpaRepository<PredictionResult, Long> {
    List<PredictionResult> findByExperimentIdOrderByCreatedAtAsc(String experimentId);
    void deleteByExperimentId(String experimentId);
}
