package th.ac.ipm.inspection.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import th.ac.ipm.inspection.model.DocumentRejectTypeEntity;

public interface DocumentRejectTypeRepository extends MongoRepository<DocumentRejectTypeEntity, String> {
    List<DocumentRejectTypeEntity> findByIsActiveTrueOrderByRejectionTypeIdAsc();

    Optional<DocumentRejectTypeEntity> findByRejectionTypeId(Integer rejectionTypeId);
}
