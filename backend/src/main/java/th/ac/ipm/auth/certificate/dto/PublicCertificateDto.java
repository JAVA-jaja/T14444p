package th.ac.ipm.auth.certificate.dto;

import th.ac.ipm.auth.certificate.model.CertificateStatus;

import java.time.LocalDate;

public record PublicCertificateDto(
        String certificateNumber,
        String farmerName,
        String varietyName,
        LocalDate issueDate,
        LocalDate validFrom,
        LocalDate expiryDate,
        CertificateStatus status,
        String statusLabel
) {
}
