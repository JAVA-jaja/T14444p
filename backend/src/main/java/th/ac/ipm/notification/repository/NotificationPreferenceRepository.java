package th.ac.ipm.notification.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import th.ac.ipm.notification.model.NotificationPreferenceEntity;

public interface NotificationPreferenceRepository extends MongoRepository<NotificationPreferenceEntity, String> {
    Optional<NotificationPreferenceEntity> findByUserIdAndType(String userId, String type);
    List<NotificationPreferenceEntity> findByUserId(String userId);
}
