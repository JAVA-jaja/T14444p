package th.ac.ipm.auth.certificate.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CertApiError(
        OffsetDateTime timestamp,
        int status,
        String message,
        Map<String, String> errors
) {
    private static final ZoneId BANGKOK = ZoneId.of("Asia/Bangkok");

    public static CertApiError of(int status, String message, Map<String, String> errors) {
        return new CertApiError(OffsetDateTime.now(BANGKOK), status, message, errors);
    }
}
