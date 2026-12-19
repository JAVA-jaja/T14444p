package th.ac.ipm.application.dto;

public record CancelApplicationRequest(
        String cancelReason,
        String reason
) {
    public String resolvedReason() {
        if (cancelReason != null && !cancelReason.isBlank()) return cancelReason;
        return reason != null ? reason : "";
    }
}
