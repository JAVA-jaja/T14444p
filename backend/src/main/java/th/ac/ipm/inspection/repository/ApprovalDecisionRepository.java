package th.ac.ipm.inspection.repository;

import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import th.ac.ipm.inspection.model.ApprovalDecisionEntity;

public interface ApprovalDecisionRepository extends MongoRepository<ApprovalDecisionEntity, String> {
    Optional<ApprovalDecisionEntity> findByApplicationId(Integer applicationId);
}
