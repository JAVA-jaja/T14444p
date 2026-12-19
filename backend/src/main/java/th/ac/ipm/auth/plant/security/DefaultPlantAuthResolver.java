package th.ac.ipm.auth.plant.security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.plant.exception.PlantException;
import th.ac.ipm.auth.service.TokenSession;
import th.ac.ipm.auth.service.TokenSessionStore;

/**
 * ตัวตรวจ token ของระบบทะเบียนพันธุ์พืช:
 * ตรวจสอบ Bearer token ผ่าน TokenSessionStore ที่ออกโดย AuthService
 * โดยไม่เชื่อ role จาก client และไม่ปิดการตรวจสิทธิ์
 */
@Component
public class DefaultPlantAuthResolver implements PlantAuthResolver {

    private final TokenSessionStore sessionStore;

    public DefaultPlantAuthResolver(TokenSessionStore sessionStore) {
        this.sessionStore = sessionStore;
    }

    @Override
    public PlantOfficerPrincipal requireVerifier(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new PlantException(HttpStatus.UNAUTHORIZED, "กรุณาเข้าสู่ระบบ");
        }
        String token = authorizationHeader.substring(7).trim();
        if (token.isEmpty()) {
            throw new PlantException(HttpStatus.UNAUTHORIZED, "กรุณาเข้าสู่ระบบ");
        }
        TokenSession session = sessionStore.findValid(token)
                .orElseThrow(() -> new PlantException(HttpStatus.UNAUTHORIZED, "เซสชันหมดอายุหรือไม่ถูกต้อง กรุณาเข้าสู่ระบบใหม่"));
        if (!"Verifier".equals(session.getRole())) {
            throw new PlantException(
                    HttpStatus.FORBIDDEN,
                    "ไม่มีสิทธิ์ดำเนินการนี้ (ต้องเป็นเจ้าหน้าที่ Verifier เท่านั้น)"
            );
        }
        return new PlantOfficerPrincipal(session.getUserId(), session.getName(), session.getRole());
    }
}
