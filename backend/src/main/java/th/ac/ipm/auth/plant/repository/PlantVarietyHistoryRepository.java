package th.ac.ipm.auth.plant.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import th.ac.ipm.auth.plant.model.PlantVarietyHistory;

import java.util.List;

public interface PlantVarietyHistoryRepository extends MongoRepository<PlantVarietyHistory, String> {
    List<PlantVarietyHistory> findByVarietyIdOrderByUpdatedAtDesc(String varietyId);
}
