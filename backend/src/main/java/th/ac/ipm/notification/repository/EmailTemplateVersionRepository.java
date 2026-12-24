package th.ac.ipm.notification.repository;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import th.ac.ipm.notification.model.EmailTemplateVersionEntity;

public interface EmailTemplateVersionRepository extends MongoRepository<EmailTemplateVersionEntity, String> {
    List<EmailTemplateVersionEntity> findByTypeOrderByVersionDesc(String type);
}
