package th.ac.ipm.auth.certificate.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import th.ac.ipm.auth.certificate.model.RenewalRequest;

import java.util.List;

public interface RenewalRequestRepository extends JpaRepository<RenewalRequest, String> {
    List<RenewalRequest> findByFarmerIdOrderBySubmittedAtDesc(String farmerId);
    List<RenewalRequest> findByPreviousCertificateIdOrderBySubmittedAtDesc(String previousCertificateId);
    boolean existsByPreviousCertificateIdAndStatus(String previousCertificateId, String status);
    List<RenewalRequest> findByStatus(String status);
}
