package th.ac.ipm.auth.service;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.dto.LoginRequest;
import th.ac.ipm.auth.dto.LoginResponse;
import th.ac.ipm.auth.platform.master.UserAccount;

@Service
public class AuthService {
    @Value("${app.auth.username:}") private String configuredUsername;
    @Value("${app.auth.password:}") private String configuredPassword;
    @Value("${app.auth.test-accounts-enabled:true}") private boolean testAccountsEnabled;

    private final TokenSessionStore sessionStore;
    private final MongoTemplate mongoTemplate;

    /* Fixed local test accounts for the four roles. Never use these credentials in production. */
    private static final Map<String, TestAccount> TEST_ACCOUNTS = Map.of(
        "public@t14.test", new TestAccount("U-0005", "PublicT14!2026", "Public", "กมลชนก แสงทอง"),
        "farmer@t14.test", new TestAccount("U-0003", "FarmerT14!2026", "Farmer", "ประยูร ทำนาดี"),
        "verifier@t14.test", new TestAccount("U-0002", "VerifierT14!2026", "Verifier", "วิภา ตรวจดี"),
        "admin@t14.test", new TestAccount("U-0001", "AdminT14!2026", "Admin", "สมชาย ใจดี")
    );

    @Autowired
    public AuthService(TokenSessionStore sessionStore, ObjectProvider<MongoTemplate> mongoProvider) {
        this.sessionStore = sessionStore;
        this.mongoTemplate = mongoProvider.getIfAvailable();
    }

    public AuthService(TokenSessionStore sessionStore) {
        this.sessionStore = sessionStore;
        this.mongoTemplate = null;
    }

    public LoginResponse login(LoginRequest request) {
        String username = request.username().trim();
        String normalized = username.toLowerCase(Locale.ROOT);
        TestAccount testAccount = TEST_ACCOUNTS.get(normalized);
        if (testAccountsEnabled && testAccount != null && testAccount.password().equals(request.password())) {
            ResolvedAccount resolved = resolveFromDirectory(normalized, testAccount);
            return success(resolved.userId(), resolved.role(), resolved.name(), request.remember());
        }

        if (configuredUsername.isBlank() || configuredPassword.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "ระบบยืนยันตัวตนยังไม่ได้ตั้งค่า กรุณาติดต่อผู้ดูแลระบบ");
        }
        if (!configuredUsername.equals(username) || !configuredPassword.equals(request.password())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "ชื่อผู้ใช้หรือรหัสผ่านไม่ถูกต้อง");
        }
        // Keep the configured local administrator login working while returning its actual role to the frontend.
        return success("U-0001", "Admin", "สมชาย ใจดี", request.remember());
    }

    private ResolvedAccount resolveFromDirectory(String email, TestAccount fallback) {
        if (mongoTemplate == null) {
            return new ResolvedAccount(fallback.userId(), fallback.role(), fallback.name());
        }
        try {
            UserAccount acc = mongoTemplate.findOne(
                    Query.query(Criteria.where("email").regex("^" + Pattern.quote(email) + "$", "i")),
                    UserAccount.class,
                    "user_accounts"
            );
            if (acc != null) {
                if (!"active".equalsIgnoreCase(acc.status)) {
                    throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "บัญชีนี้ถูกระงับการใช้งาน กรุณาติดต่อผู้ดูแลระบบ");
                }
                String uid = acc.id != null && !acc.id.isBlank() ? acc.id : fallback.userId();
                String role = acc.role != null && !acc.role.isBlank() ? acc.role : fallback.role();
                String name = acc.name != null && !acc.name.isBlank() ? acc.name : fallback.name();
                return new ResolvedAccount(uid, role, name);
            }
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ignored) {
        }
        return new ResolvedAccount(fallback.userId(), fallback.role(), fallback.name());
    }

    public void logout(String authorizationHeader) {
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            String token = authorizationHeader.substring(7).trim();
            if (!token.isEmpty()) {
                sessionStore.revoke(token);
            }
        }
    }

    private LoginResponse success(String userId, String role, String name, boolean remember) {
        String token = UUID.randomUUID().toString();
        sessionStore.create(token, userId, name, role, remember);
        return new LoginResponse(token, "Bearer", "เข้าสู่ระบบสำเร็จ", role, name);
    }

    private record TestAccount(String userId, String password, String role, String name) { }
    private record ResolvedAccount(String userId, String role, String name) { }
}
