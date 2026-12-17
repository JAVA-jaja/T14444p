package th.ac.ipm.auth.certificate.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import th.ac.ipm.auth.certificate.model.StoredFile;

public interface StoredFileRepository extends JpaRepository<StoredFile, String> {
}
