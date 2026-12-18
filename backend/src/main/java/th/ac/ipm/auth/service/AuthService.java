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
        UserAccount account = findAccount(normalized, testAccount);
        boolean passwordOk = account != null && account.passwordHash != null
                ? Passwords.matches(request.password(), account.passwordHash) // a password set by the user replaces the fixed test one
                : isTestPassword(testAccount, request.password());
        if (passwordOk) {
            if (account == null) return success(testAccount.userId(), testAccount.role(), testAccount.name(), request.remember());
            if (!"active".equalsIgnoreCase(account.status)) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "บัญชีนี้ถูกระงับการใช้งาน กรุณาติดต่อผู้ดูแลระบบ");
            }
            return success(account.id, account.role, account.name, request.remember());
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

    private boolean isTestPassword(TestAccount testAccount, String password) {
        return testAccountsEnabled && testAccount != null && testAccount.password().equals(password);
    }

    /** The account with this e-mail; a test account whose e-mail was changed is still found by its id. */
    private UserAccount findAccount(String email, TestAccount testAccount) {
        if (mongoTemplate == null) return null;
        UserAccount account = mongoTemplate.findOne(
                Query.query(Criteria.where("email").regex("^" + Pattern.quote(email) + "$", "i")), UserAccount.class, "user_accounts");
        return account != null || testAccount == null ? account
                : mongoTemplate.findById(testAccount.userId(), UserAccount.class, "user_accounts");
    }

    /** Checks the current password before a change (accounts without one of their own: the fixed test password). */
    public boolean passwordMatches(UserAccount account, String password) {
        if (account.passwordHash != null) return Passwords.matches(password, account.passwordHash);
        return TEST_ACCOUNTS.values().stream().anyMatch(t -> t.userId().equals(account.id) && isTestPassword(t, password));
    }

    /** Session token for a user Google has verified, so every subsystem checks the same kind of token. */
    public String issueGoogleToken(String userId, String name, String role) {
        String token = UUID.randomUUID().toString();
        sessionStore.create(token, userId, name, role, false);
        return token;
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
}
