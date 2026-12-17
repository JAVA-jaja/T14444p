package th.ac.ipm.auth.plant.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import th.ac.ipm.auth.plant.model.PlantVariety;

import java.util.Optional;

public interface PlantVarietyRepository extends JpaRepository<PlantVariety, String>, JpaSpecificationExecutor<PlantVariety> {
    Optional<PlantVariety> findByCode(String code);
    boolean existsByCode(String code);
}
