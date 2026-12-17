package th.ac.ipm.auth.certificate.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import th.ac.ipm.auth.certificate.model.Certificate;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends MongoRepository<Certificate, String> {
    Optional<Certificate> findByCertificateNumber(String certificateNumber);
    Optional<Certificate> findByApplicationId(String applicationId);
    List<Certificate> findByFarmerId(String farmerId);
    Optional<Certificate> findByPreviousCertificateId(String previousCertificateId);
    boolean existsByPreviousCertificateId(String previousCertificateId);
}
