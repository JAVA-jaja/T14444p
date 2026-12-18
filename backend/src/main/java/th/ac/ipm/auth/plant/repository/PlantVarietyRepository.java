package th.ac.ipm.auth.plant.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import th.ac.ipm.auth.plant.model.PlantVariety;

import java.util.Optional;

public interface PlantVarietyRepository extends MongoRepository<PlantVariety, String> {
    Optional<PlantVariety> findByCode(String code);
    boolean existsByCode(String code);
}
