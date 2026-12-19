package th.ac.ipm.notification.dto;

public record EmailSendResult(boolean success, String message, String error) {
    public static EmailSendResult ok(String message) {
        return new EmailSendResult(true, message, null);
    }

    public static EmailSendResult fail(String error) {
        return new EmailSendResult(false, "ส่งอีเมลไม่สำเร็จ", error);
    }
}
