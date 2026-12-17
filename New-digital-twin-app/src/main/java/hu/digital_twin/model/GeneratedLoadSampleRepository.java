package hu.digital_twin.model;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GeneratedLoadSampleRepository extends JpaRepository<GeneratedLoadSample, Long> {
    List<GeneratedLoadSample> findByExperimentIdOrderByElapsedSecondsAscIdAsc(String experimentId);
    void deleteByExperimentId(String experimentId);
}
