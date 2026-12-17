package th.ac.ipm.auth.users;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.platform.master.RoleAccess;
import th.ac.ipm.auth.platform.master.RoleAccessRepository;
import th.ac.ipm.auth.platform.master.UserAccount;
import th.ac.ipm.auth.platform.master.UserAccountRepository;
import th.ac.ipm.auth.platform.master.UserAuditEntry;
import th.ac.ipm.auth.platform.master.UserAuditRepository;

@Service
public class UserAdminService {
    private static final Set<String> ROLES = Set.of("Admin", "Verifier", "Farmer", "Public");
    private static final Set<String> STATUSES = Set.of("active", "suspended", "disabled");
    private static final List<String> SYSTEMS = List.of("home", "users", "roles", "audit", "notifications", "applications", "plants", "requirements", "reports", "approvals", "documents", "certificates", "laws");

    private final UserAccountRepository userRepository;
    private final RoleAccessRepository roleAccessRepository;
    private final UserAuditRepository auditRepository;

    public UserAdminService(
            UserAccountRepository userRepository,
            RoleAccessRepository roleAccessRepository,
            UserAuditRepository auditRepository
    ) {
        this.userRepository = userRepository;
        this.roleAccessRepository = roleAccessRepository;
        this.auditRepository = auditRepository;
    }

    public List<UserAccount> list() {
        return userRepository.findAll().stream()
                .sorted((a, b) -> a.name.compareToIgnoreCase(b.name))
                .toList();
    }

    @Transactional
    public UserAccount create(AccountInput input, String actor) {
        validate(input);
        String email = normalize(input.email());
        if (userRepository.existsByEmailIgnoreCase(email)) conflict("อีเมลนี้มีบัญชีผู้ใช้แล้ว");
        UserAccount user = new UserAccount();
        user.id = nextId();
        apply(user, input);
        userRepository.save(user);
        audit(actor, "สร้างบัญชี", user.name, "บทบาท " + user.role);
        return user;
    }

    @Transactional
    public UserAccount update(String id, AccountInput input, String actor) {
        validate(input);
        UserAccount user = get(id);
        String email = normalize(input.email());
        boolean used = userRepository.findByEmailIgnoreCase(email).map(u -> !u.id.equals(id)).orElse(false);
        if (used) conflict("อีเมลนี้มีบัญชีผู้ใช้แล้ว");
        apply(user, input);
        userRepository.save(user);
        audit(actor, "แก้ไขข้อมูลบัญชี", user.name, "ปรับปรุงข้อมูลบัญชีผู้ใช้");
        return user;
    }

    @Transactional
    public UserAccount status(String id, StatusInput input, String actor) {
        if (input == null || !STATUSES.contains(input.status())) bad("สถานะบัญชีไม่ถูกต้อง");
        UserAccount user = get(id);
        user.status = input.status();
        user.reason = "active".equals(user.status) ? "" : safe(input.reason());
        user.updatedAt = Instant.now();
        userRepository.save(user);
        audit(actor, "active".equals(user.status) ? "ปลดระงับบัญชี" : "suspended".equals(user.status) ? "ระงับบัญชี" : "ปิดใช้งานบัญชี", user.name, user.reason);
        return user;
    }

    public UserAccount profile(String name) {
        return userRepository.findFirstByName(name).orElse(null);
    }

    @Transactional
    public UserAccount updateProfile(String name, ProfileInput input) {
        UserAccount user = profile(name);
        if (user == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "ไม่พบบัญชีผู้ใช้");
        if (input == null || input.name() == null || input.name().isBlank() || input.email() == null || !input.email().matches("(?i)^\\S+@\\S+\\.\\S+$")) bad("กรุณากรอกชื่อและอีเมลที่ถูกต้อง");
        String email = normalize(input.email());
        if (!user.email.equalsIgnoreCase(email) && userRepository.existsByEmailIgnoreCase(email)) conflict("อีเมลนี้มีบัญชีผู้ใช้แล้ว");
        user.name = input.name().trim();
        user.email = email;
        user.phone = safe(input.phone());
        user.address = safe(input.address());
        user.updatedAt = Instant.now();
        userRepository.save(user);
        audit(name, "แก้ไขข้อมูลส่วนตัว", user.name, "อัปเดตโปรไฟล์");
        return user;
    }

    public Map<String, List<String>> access() {
        Map<String, List<String>> result = new java.util.LinkedHashMap<>();
        for (String role : List.of("Admin", "Verifier", "Farmer", "Public")) {
            RoleAccess saved = roleAccessRepository.findById(role).orElse(null);
            result.put(role, saved == null ? defaults(role) : saved.systems);
        }
        return result;
    }

    @Transactional
    public Map<String, List<String>> saveAccess(Map<String, List<String>> matrix, String actor) {
        if (matrix == null) bad("ข้อมูลสิทธิ์ไม่ถูกต้อง");
        for (String role : List.of("Admin", "Verifier", "Farmer", "Public")) {
            List<String> systems = matrix.get(role);
            if (systems == null || systems.stream().anyMatch(s -> !SYSTEMS.contains(s))) bad("พบระบบที่ไม่รู้จักในตารางสิทธิ์");
            if (!systems.contains("home")) bad("ทุกบทบาทต้องเข้าถึงหน้าแรกได้");
            if ("Admin".equals(role) && !systems.containsAll(SYSTEMS)) bad("สิทธิ์ผู้ดูแลระบบต้องครอบคลุมทุกระบบ");
            RoleAccess row = new RoleAccess();
            row.role = role;
            row.systems = systems.stream().distinct().toList();
            roleAccessRepository.save(row);
        }
        audit(actor, "ปรับสิทธิ์บทบาท", "ทุกบทบาท", "แก้ไขตารางสิทธิ์");
        return access();
    }

    public List<UserAuditEntry> audit() {
        return auditRepository.findTop1000ByOrderByAtDesc();
    }

    public record AccountInput(String name, String email, String phone, String address, String role) { }
    public record ProfileInput(String name, String email, String phone, String address) { }
    public record StatusInput(String status, String reason) { }

    private void validate(AccountInput x) {
        if (x == null || x.name() == null || x.name().isBlank() || x.email() == null || !x.email().matches("(?i)^\\S+@\\S+\\.\\S+$")) bad("กรุณากรอกชื่อและอีเมลที่ถูกต้อง");
        if (x.role() == null || !ROLES.contains(x.role())) bad("บทบาทบัญชีไม่ถูกต้อง");
    }

    private UserAccount get(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ไม่พบบัญชีผู้ใช้"));
    }

    private void apply(UserAccount u, AccountInput x) {
        u.name = x.name().trim();
        u.email = normalize(x.email());
        u.phone = safe(x.phone());
        u.address = safe(x.address());
        u.role = x.role();
        u.updatedAt = Instant.now();
    }

    private String nextId() {
        long n = userRepository.count() + 1;
        String id;
        do {
            id = String.format("U-%04d", n++);
        } while (userRepository.existsById(id));
        return id;
    }

    private void audit(String actor, String action, String target, String detail) {
        UserAuditEntry e = new UserAuditEntry();
        e.actor = actor;
        e.action = action;
        e.target = target;
        e.detail = detail;
        auditRepository.save(e);
    }

    private static List<String> defaults(String role) {
        return switch (role) {
            case "Admin" -> SYSTEMS;
            case "Verifier" -> List.of("home","notifications","applications","plants","requirements","reports","approvals","documents","certificates","laws");
            case "Farmer" -> List.of("home","applications","plants","requirements","documents","certificates");
            default -> List.of("home","plants","requirements","laws");
        };
    }

    private static String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }
    private static String safe(String x) { return x == null ? "" : x.trim(); }
    private static void bad(String m) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, m); }
    private static void conflict(String m) { throw new ResponseStatusException(HttpStatus.CONFLICT, m); }
}
