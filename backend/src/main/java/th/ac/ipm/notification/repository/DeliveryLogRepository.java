package th.ac.ipm.notification.repository;

import java.time.Instant;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import th.ac.ipm.notification.model.DeliveryLogEntity;

public interface DeliveryLogRepository extends MongoRepository<DeliveryLogEntity, String> {
    List<DeliveryLogEntity> findByStatusAndNextRetryAtLessThanEqual(String status, Instant now);
    List<DeliveryLogEntity> findAllByOrderByCreatedAtDesc();
    List<DeliveryLogEntity> findByStatusOrderByCreatedAtDesc(String status);
}
