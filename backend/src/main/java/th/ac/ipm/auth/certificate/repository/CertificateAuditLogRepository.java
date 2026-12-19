package th.ac.ipm.auth.certificate.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import th.ac.ipm.auth.certificate.model.CertificateAuditLog;

import java.util.List;

public interface CertificateAuditLogRepository extends MongoRepository<CertificateAuditLog, String> {
    List<CertificateAuditLog> findByCertificateIdOrderByTimestampDesc(String certificateId);
}
