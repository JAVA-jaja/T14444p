package th.ac.ipm.notification.repository;

import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import th.ac.ipm.notification.model.EmailTemplateEntity;

public interface EmailTemplateRepository extends MongoRepository<EmailTemplateEntity, String> {
    Optional<EmailTemplateEntity> findByType(String type);
}
