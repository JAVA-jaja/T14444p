package th.ac.ipm.auth.certificate.dto;

import th.ac.ipm.auth.certificate.model.RenewalRequest;

import java.util.List;

public record RenewalPageResponse(
        List<RenewalRequest> items,
        int page,
        int size,
        long total
) {
}
