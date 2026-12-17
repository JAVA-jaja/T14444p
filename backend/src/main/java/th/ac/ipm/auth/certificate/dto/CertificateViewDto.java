package th.ac.ipm.auth.certificate.dto;

import th.ac.ipm.auth.certificate.model.CertificateStatus;

import java.time.Instant;
import java.time.LocalDate;

public record CertificateViewDto(
        String id,
        String certificateNumber,
        String certificateType,
        String applicationId,
        String farmerId,
        String farmerName,
        String varietyId,
        String varietyName,
        String plantingArea,
        CertificateStatus status,
        String statusLabel,
        CertificateStatus storedStatus,
        LocalDate issueDate,
        LocalDate validFrom,
        LocalDate expiryDate,
        String previousCertificateId,
        String revokeReason,
        String evidenceFileId,
        String pdfUrl,
        String qrUrl,
        boolean canRenew,
        boolean hasPendingRenewal,
        boolean hasRenewedChild,
        String renewedCertificateId,
        Instant updatedAt,
        Long version
) {
}
