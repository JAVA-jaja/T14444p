package th.ac.ipm.auth.certificate.dto;

public record CertificateKpiDto(
        long total,
        long expiringOrPending,
        long suspendedOrRevoked
) {
}
