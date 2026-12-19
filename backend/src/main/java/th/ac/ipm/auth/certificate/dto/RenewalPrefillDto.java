package th.ac.ipm.auth.certificate.dto;

import th.ac.ipm.auth.certificate.model.CertificateStatus;

import java.time.LocalDate;

public record RenewalPrefillDto(
        String previousCertificateId,
        String certificateNumber,
        String farmerName,
        String varietyId,
        String varietyName,
        String plantingArea,
        LocalDate expiryDate,
        CertificateStatus status,
        String statusLabel
) {
}
