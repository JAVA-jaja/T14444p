package th.ac.ipm.application.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import th.ac.ipm.application.model.ApplicationEntity;

public interface ApplicationRepository extends MongoRepository<ApplicationEntity, String> {
    Optional<ApplicationEntity> findByApplicationId(Integer applicationId);

    List<ApplicationEntity> findAllByOrderByUpdatedAtDesc();

    List<ApplicationEntity> findByCurrentStatusNotInOrderByUpdatedAtDesc(List<String> excludedStatuses);
}
