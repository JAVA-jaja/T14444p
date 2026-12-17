package th.ac.ipm.auth.certificate.dto;

import th.ac.ipm.auth.certificate.model.RenewalRequest;

import java.util.List;

public record CertificateHistoryChainDto(
        List<CertificateViewDto> certificates,
        List<RenewalRequest> renewals
) {
}
