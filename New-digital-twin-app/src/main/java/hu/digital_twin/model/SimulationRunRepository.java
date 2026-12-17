package hu.digital_twin.model;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SimulationRunRepository extends JpaRepository<SimulationRun, Long> {
    List<SimulationRun> findByExperimentId(String experimentId);
    void deleteByExperimentId(String experimentId);
}
