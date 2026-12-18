package th.ac.ipm.inspection.repository;

import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import th.ac.ipm.inspection.model.TaskAssignmentEntity;

public interface TaskAssignmentRepository extends MongoRepository<TaskAssignmentEntity, String> {
    Optional<TaskAssignmentEntity> findByApplicationId(Integer applicationId);
}
