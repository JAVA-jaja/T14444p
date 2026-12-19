package th.ac.ipm.auth.users;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.dto.RegisterRequest;
import th.ac.ipm.auth.platform.CurrentUser;
import th.ac.ipm.auth.platform.master.RoleAccess;
import th.ac.ipm.auth.platform.master.UserAccount;
import th.ac.ipm.auth.platform.master.UserAuditEntry;
import th.ac.ipm.auth.service.AuthService;
import th.ac.ipm.auth.service.Passwords;
import th.ac.ipm.auth.service.TokenSessionStore;

@Service
public class UserAdminService {
    private static final Set<String> ROLES = Set.of("Admin", "Verifier", "Farmer", "Public");
    private static final Set<String> STATUSES = Set.of("active", "suspended", "disabled");
    private static final List<String> SYSTEMS = List.of("home", "users", "roles", "audit", "notifications", "applications", "plants", "requirements", "reports", "approvals", "documents", "certificates", "laws");
    private static final Set<String> SELF_SERVICE_ROLES = Set.of("Farmer", "Public");
    private final MongoTemplate mongo;
    private final TokenSessionStore sessions;
    private final AuthService auth;
    public UserAdminService(MongoTemplate mongo, TokenSessionStore sessions, AuthService auth) { this.mongo = mongo; this.sessions = sessions; this.auth = auth; }

    public List<UserAccount> list() { return mongo.findAll(UserAccount.class, "user_accounts").stream().sorted((a,b) -> a.name.compareToIgnoreCase(b.name)).toList(); }
    public UserAccount create(AccountInput input, String actor) {
        validate(input);
        String email = normalize(input.email());
        if (mongo.exists(Query.query(org.springframework.data.mongodb.core.query.Criteria.where("email").is(email)), UserAccount.class)) conflict("อีเมลนี้มีบัญชีผู้ใช้แล้ว");
        UserAccount user = new UserAccount(); user.id = nextId(); apply(user, input); setInitialPassword(user, input.password()); mongo.insert(user); audit(actor, "สร้างบัญชี", user.name, "บทบาท " + user.role); return user;
    }
    /** Self-registration from the public page: Farmer or Public only. */
    public UserAccount register(RegisterRequest input) {
        if (input == null || input.role() == null || !SELF_SERVICE_ROLES.contains(input.role())) bad("เลือกบทบาทที่เปิดให้สมัครด้วยตนเอง");
        Passwords.hash(input.password()); // required here, optional when an Admin creates the account
        return create(new AccountInput(input.name(), input.email(), "", "", input.role(), input.password()), input.name() == null ? "" : input.name().trim());
    }
    public UserAccount update(String id, AccountInput input, CurrentUser admin) {
        String actor = admin.name();
        validate(input); UserAccount user = get(id); String email = normalize(input.email());
        boolean used = mongo.find(Query.query(org.springframework.data.mongodb.core.query.Criteria.where("email").is(email)), UserAccount.class, "user_accounts").stream().anyMatch(u -> !u.id.equals(id));
        if (used) conflict("อีเมลนี้มีบัญชีผู้ใช้แล้ว");
        boolean roleChanged = !input.role().equals(user.role);
        if (roleChanged && id.equals(admin.id())) conflict("เปลี่ยนบทบาทของบัญชีตนเองไม่ได้");
        boolean passwordChanged = input.password() != null && !input.password().isBlank();
        apply(user, input); setInitialPassword(user, input.password()); mongo.save(user);
        if (roleChanged || (passwordChanged && !id.equals(admin.id()))) sessions.revokeUser(id); else sessions.renameUser(id, user.name);
        audit(actor, "แก้ไขข้อมูลบัญชี", user.name, "ปรับปรุงข้อมูลบัญชีผู้ใช้"); return user;
    }
    public UserAccount status(String id, StatusInput input, CurrentUser admin) {
        String actor = admin.name();
        if (input == null || !STATUSES.contains(input.status())) bad("สถานะบัญชีไม่ถูกต้อง");
        if (id.equals(admin.id()) && !"active".equals(input.status())) conflict("ระงับหรือปิดบัญชีตนเองไม่ได้");
        UserAccount user = get(id); user.status = input.status(); user.reason = "active".equals(user.status) ? "" : safe(input.reason()); user.updatedAt = Instant.now();
        mongo.save(user); if (!"active".equals(user.status)) sessions.revokeUser(id);
        audit(actor, "active".equals(user.status) ? "ปลดระงับบัญชี" : "suspended".equals(user.status) ? "ระงับบัญชี" : "ปิดใช้งานบัญชี", user.name, user.reason); return user;
    }
    public UserAccount profile(String id) { return get(id); }
    public UserAccount updateProfile(String id, ProfileInput input) {
        UserAccount user = get(id);
        if (input == null || input.name() == null || input.name().isBlank() || input.email() == null || !input.email().matches("(?i)^\\S+@\\S+\\.\\S+$")) bad("กรุณากรอกชื่อและอีเมลที่ถูกต้อง");
        if (!user.email.equalsIgnoreCase(normalize(input.email())) && mongo.exists(Query.query(org.springframework.data.mongodb.core.query.Criteria.where("email").is(normalize(input.email()))), UserAccount.class)) conflict("อีเมลนี้มีบัญชีผู้ใช้แล้ว");
        user.name = input.name().trim(); user.email = normalize(input.email()); user.phone = safe(input.phone()); user.address = safe(input.address()); user.updatedAt = Instant.now();
        mongo.save(user); sessions.renameUser(id, user.name); audit(user.name, "แก้ไขข้อมูลส่วนตัว", user.name, "อัปเดตโปรไฟล์"); return user;
    }
    /** Changes the user's own password; other devices are signed out, so the caller gets a new session. */
    public void changePassword(String id, PasswordInput input) {
        UserAccount user = get(id);
        if (input == null || !auth.passwordMatches(user, input.currentPassword())) bad("รหัสผ่านปัจจุบันไม่ถูกต้อง");
        user.passwordHash = Passwords.hash(input.newPassword()); user.updatedAt = Instant.now();
        mongo.save(user); sessions.revokeUser(id); audit(user.name, "เปลี่ยนรหัสผ่าน", user.name, "");
    }
    public Map<String, List<String>> access() {
        Map<String,List<String>> result = new java.util.LinkedHashMap<>();
        for (String role : List.of("Admin", "Verifier", "Farmer", "Public")) {
            RoleAccess saved = mongo.findById(role, RoleAccess.class, "role_access"); result.put(role, saved == null ? defaults(role) : saved.systems);
        }
        return result;
    }
    public Map<String,List<String>> saveAccess(Map<String,List<String>> matrix, String actor) {
        if (matrix == null) bad("ข้อมูลสิทธิ์ไม่ถูกต้อง");
        for (String role : List.of("Admin", "Verifier", "Farmer", "Public")) {
            List<String> systems = matrix.get(role);
            if (systems == null || systems.stream().anyMatch(s -> !SYSTEMS.contains(s))) bad("พบระบบที่ไม่รู้จักในตารางสิทธิ์");
            if (!systems.contains("home")) bad("ทุกบทบาทต้องเข้าถึงหน้าแรกได้");
            if ("Admin".equals(role) && !systems.containsAll(SYSTEMS)) bad("สิทธิ์ผู้ดูแลระบบต้องครอบคลุมทุกระบบ");
            RoleAccess row = new RoleAccess(); row.role = role; row.systems = systems.stream().distinct().toList(); mongo.save(row);
        }
        audit(actor, "ปรับสิทธิ์บทบาท", "ทุกบทบาท", "แก้ไขตารางสิทธิ์"); return access();
    }
    public List<UserAuditEntry> audit() { Query q = new Query().with(Sort.by(Sort.Direction.DESC, "at")).limit(1000); return mongo.find(q, UserAuditEntry.class, "user_audit"); }
    public record AccountInput(String name, String email, String phone, String address, String role, String password) { }
    public record PasswordInput(String currentPassword, String newPassword) { }
    public record ProfileInput(String name, String email, String phone, String address) { }
    public record StatusInput(String status, String reason) { }
    private void validate(AccountInput x) {
        if (x == null || x.name() == null || x.name().isBlank() || x.email() == null || !x.email().matches("(?i)^\\S+@\\S+\\.\\S+$")) bad("กรุณากรอกชื่อและอีเมลที่ถูกต้อง");
        if (x.role() == null || !ROLES.contains(x.role())) bad("บทบาทบัญชีไม่ถูกต้อง");
    }
    private static void setInitialPassword(UserAccount user, String password) {
        if (password != null && !password.isBlank()) user.passwordHash = Passwords.hash(password);
    }
    private UserAccount get(String id) { UserAccount u = mongo.findById(id, UserAccount.class, "user_accounts"); if (u == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "ไม่พบบัญชีผู้ใช้"); return u; }
    private void apply(UserAccount u, AccountInput x) { u.name=x.name().trim();u.email=normalize(x.email());u.phone=safe(x.phone());u.address=safe(x.address());u.role=x.role();u.updatedAt=Instant.now(); }
    private String nextId() { long n = mongo.count(new Query(), UserAccount.class, "user_accounts") + 1; String id; do { id=String.format("U-%04d",n++); } while(mongo.exists(Query.query(org.springframework.data.mongodb.core.query.Criteria.where("_id").is(id)), UserAccount.class, "user_accounts")); return id; }
    private void audit(String actor,String action,String target,String detail) { UserAuditEntry e=new UserAuditEntry();e.actor=actor;e.action=action;e.target=target;e.detail=detail;mongo.insert(e); }
    private static List<String> defaults(String role) { return switch(role) { case "Admin" -> SYSTEMS; case "Verifier" -> List.of("home","notifications","applications","plants","requirements","reports","approvals","documents","certificates","laws"); case "Farmer" -> List.of("home","applications","plants","requirements","documents","certificates"); default -> List.of("home","plants","requirements","laws"); }; }
    private static String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }
    private static String safe(String x) { return x == null ? "" : x.trim(); }
    private static void bad(String m) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST,m); }
    private static void conflict(String m) { throw new ResponseStatusException(HttpStatus.CONFLICT,m); }
}
