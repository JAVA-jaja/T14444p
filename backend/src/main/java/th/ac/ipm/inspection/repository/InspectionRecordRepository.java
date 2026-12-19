package th.ac.ipm.inspection.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import th.ac.ipm.inspection.model.InspectionRecordEntity;

public interface InspectionRecordRepository extends MongoRepository<InspectionRecordEntity, String> {
    Optional<InspectionRecordEntity> findFirstByApplicationIdOrderByInspectedAtDesc(Integer applicationId);

    List<InspectionRecordEntity> findAllByOrderByInspectedAtDesc();
}
