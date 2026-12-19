package th.ac.ipm.auth.certificate.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import th.ac.ipm.auth.certificate.model.StoredFile;

public interface StoredFileRepository extends MongoRepository<StoredFile, String> {
}
