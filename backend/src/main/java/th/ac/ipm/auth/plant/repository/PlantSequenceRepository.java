package th.ac.ipm.auth.plant.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import th.ac.ipm.auth.plant.model.PlantSequence;

import java.util.Optional;

public interface PlantSequenceRepository extends JpaRepository<PlantSequence, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PlantSequence> findWithLockById(String id);
}
