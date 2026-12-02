package th.ac.ipm.auth.service;

import java.util.UUID;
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

    public LoginResponse login(LoginRequest request) {
        if (configuredUsername.isBlank() || configuredPassword.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "ระบบยืนยันตัวตนยังไม่ได้ตั้งค่า กรุณาติดต่อผู้ดูแลระบบ");
        }
        if (!configuredUsername.equals(request.username()) || !configuredPassword.equals(request.password())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "ชื่อผู้ใช้หรือรหัสผ่านไม่ถูกต้อง");
        }
        // Replace this temporary opaque value with a signed, expiring session token when an identity store is connected.
        return new LoginResponse(UUID.randomUUID().toString(), "Bearer", "เข้าสู่ระบบสำเร็จ");
    }
}
