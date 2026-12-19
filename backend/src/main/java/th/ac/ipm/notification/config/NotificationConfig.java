package th.ac.ipm.notification.config;

import java.util.List;
import java.util.Map;
import java.util.Set;

public final class NotificationConfig {

    private NotificationConfig() {}

    // ประเภทสำคัญ: ส่งทั้งเว็บและอีเมลเสมอ ไม่ดูการปิดของผู้ใช้
    public static final Set<String> CRITICAL_TYPES = Set.of(
            "CERT_EXPIRY",
            "LAW_CHANGE",
            "STATUS_REJECTED"
    );

    public static final List<String> ALL_TYPES = List.of(
            "CERT_EXPIRY",
            "LAW_CHANGE",
            "STATUS_REJECTED",
            "STATUS_APPROVED",
            "APPOINTMENT_REMINDER",
            "SYSTEM_ANNOUNCEMENT"
    );

    public record UserContact(String userId, String email, boolean emailVerified) {}

    // ข้อมูลตัวอย่างผู้ใช้พร้อมฟิลด์ email และ emailVerified
    public static final Map<String, UserContact> SAMPLE_USERS = Map.of(
            "farmer_1", new UserContact("farmer_1", "farmer1@example.com", true),
            "farmer_unverified", new UserContact("farmer_unverified", "unverified@example.com", false),
            "officer_1", new UserContact("officer_1", "officer1@example.com", true),
            "admin_1", new UserContact("admin_1", "admin@example.com", true)
    );

    public static boolean isCritical(String type) {
        return type != null && CRITICAL_TYPES.contains(type);
    }
}
