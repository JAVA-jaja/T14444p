package th.ac.ipm.auth.certificate.dto;

import java.util.List;

public record CertificatePageResponse(
        List<CertificateViewDto> items,
        int page,
        int size,
        long total
) {
}
