package th.ac.ipm.auth.plant.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PlantApiError(
        OffsetDateTime timestamp,
        int status,
        String message,
        Map<String, String> errors
) {
    private static final ZoneId BANGKOK = ZoneId.of("Asia/Bangkok");

    public static PlantApiError of(int status, String message, Map<String, String> errors) {
        return new PlantApiError(OffsetDateTime.now(BANGKOK), status, message, errors);
    }
}
