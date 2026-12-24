package th.ac.ipm.notification.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import th.ac.ipm.notification.model.NotificationEntity;

public interface NotificationRepository extends MongoRepository<NotificationEntity, String> {
    Optional<NotificationEntity> findByEventIdAndRecipientId(String eventId, String recipientId);
    List<NotificationEntity> findByRecipientIdOrderByCreatedAtDesc(String recipientId);
}
