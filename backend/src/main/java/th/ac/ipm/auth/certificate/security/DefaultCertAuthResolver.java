package th.ac.ipm.auth.certificate.security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.certificate.exception.CertException;
import th.ac.ipm.auth.service.TokenSession;
import th.ac.ipm.auth.service.TokenSessionStore;

/**
 * ตัวตรวจ token ของระบบใบรับรองและต่ออายุ:
 * ตรวจสอบ Bearer token ผ่าน TokenSessionStore ที่ออกโดย AuthService
 * โดยไม่เชื่อ role/userId จาก client และไม่ปิดการตรวจสิทธิ์
 */
@Component
public class DefaultCertAuthResolver implements CertAuthResolver {

    private final TokenSessionStore sessionStore;

    public DefaultCertAuthResolver(TokenSessionStore sessionStore) {
        this.sessionStore = sessionStore;
    }

    @Override
    public CertUserPrincipal requireAuthenticated(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new CertException(HttpStatus.UNAUTHORIZED, "กรุณาเข้าสู่ระบบ");
        }
        String token = authorizationHeader.substring(7).trim();
        if (token.isEmpty()) {
            throw new CertException(HttpStatus.UNAUTHORIZED, "กรุณาเข้าสู่ระบบ");
        }
        TokenSession session = sessionStore.findValid(token)
                .orElseThrow(() -> new CertException(HttpStatus.UNAUTHORIZED, "เซสชันหมดอายุหรือไม่ถูกต้อง กรุณาเข้าสู่ระบบใหม่"));
        return new CertUserPrincipal(session.getUserId(), session.getName(), session.getRole());
    }

    @Override
    public CertUserPrincipal requireFarmer(String authorizationHeader) {
        CertUserPrincipal user = requireAuthenticated(authorizationHeader);
        if (!user.isFarmer()) {
            throw new CertException(HttpStatus.FORBIDDEN, "ไม่มีสิทธิ์ดำเนินการนี้ (สำหรับเกษตรกรเท่านั้น)");
        }
        return user;
    }

    @Override
    public CertUserPrincipal requireVerifier(String authorizationHeader) {
        CertUserPrincipal user = requireAuthenticated(authorizationHeader);
        if (!user.isVerifier()) {
            throw new CertException(HttpStatus.FORBIDDEN, "ไม่มีสิทธิ์ดำเนินการนี้ (สำหรับผู้ตรวจสอบข้อมูลเท่านั้น)");
        }
        return user;
    }

    @Override
    public CertUserPrincipal requireFarmerOrVerifier(String authorizationHeader) {
        CertUserPrincipal user = requireAuthenticated(authorizationHeader);
        if (!user.isFarmer() && !user.isVerifier()) {
            throw new CertException(HttpStatus.FORBIDDEN, "ไม่มีสิทธิ์เข้าถึงข้อมูลนี้");
        }
        return user;
    }
}
