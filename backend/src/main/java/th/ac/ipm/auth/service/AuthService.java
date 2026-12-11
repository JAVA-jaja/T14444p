package th.ac.ipm.auth.service;

import java.util.UUID;
import java.util.Map;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.dto.LoginRequest;
import th.ac.ipm.auth.dto.LoginResponse;

@Service
public class AuthService {
    @Value("${app.auth.username:}") private String configuredUsername;
    @Value("${app.auth.password:}") private String configuredPassword;
    @Value("${app.auth.test-accounts-enabled:true}") private boolean testAccountsEnabled;

    /* Fixed local test accounts for the four roles. Never use these credentials in production. */
    private static final Map<String, TestAccount> TEST_ACCOUNTS = Map.of(
        "public@t14.test", new TestAccount("PublicT14!2026", "Public", "กมลชนก แสงทอง"),
        "farmer@t14.test", new TestAccount("FarmerT14!2026", "Farmer", "ประยูร ทำนาดี"),
        "verifier@t14.test", new TestAccount("VerifierT14!2026", "Verifier", "วิภา ตรวจดี"),
        "admin@t14.test", new TestAccount("AdminT14!2026", "Admin", "สมชาย ใจดี")
    );

    public LoginResponse login(LoginRequest request) {
        String username = request.username().trim();
        TestAccount testAccount = TEST_ACCOUNTS.get(username.toLowerCase(Locale.ROOT));
        if (testAccountsEnabled && testAccount != null && testAccount.password().equals(request.password())) {
            return success(testAccount.role(), testAccount.name());
        }

        if (configuredUsername.isBlank() || configuredPassword.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "ระบบยืนยันตัวตนยังไม่ได้ตั้งค่า กรุณาติดต่อผู้ดูแลระบบ");
        }
        if (!configuredUsername.equals(username) || !configuredPassword.equals(request.password())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "ชื่อผู้ใช้หรือรหัสผ่านไม่ถูกต้อง");
        }
        // Keep the configured local administrator login working while returning its actual role to the frontend.
        return success("Admin", "สมชาย ใจดี");
    }

    private LoginResponse success(String role, String name) {
        // Replace this temporary opaque value with a signed, expiring session token when an identity store is connected.
        return new LoginResponse(UUID.randomUUID().toString(), "Bearer", "เข้าสู่ระบบสำเร็จ", role, name);
    }

    private record TestAccount(String password, String role, String name) { }
}
