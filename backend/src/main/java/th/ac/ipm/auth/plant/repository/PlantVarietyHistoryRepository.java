package th.ac.ipm.auth.plant.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import th.ac.ipm.auth.plant.model.PlantVarietyHistory;

import java.util.List;

public interface PlantVarietyHistoryRepository extends JpaRepository<PlantVarietyHistory, String> {
    List<PlantVarietyHistory> findByVarietyIdOrderByUpdatedAtDesc(String varietyId);
}
