package th.ac.ipm.auth.certificate.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import th.ac.ipm.auth.certificate.model.CertificateAuditLog;

import java.util.List;

public interface CertificateAuditLogRepository extends JpaRepository<CertificateAuditLog, String> {
    List<CertificateAuditLog> findByCertificateIdOrderByTimestampDesc(String certificateId);
}
