package th.ac.ipm.auth.platform;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Who is calling and with which role (shared by ระบบตรวจสอบข้อกำหนดฯ and ระบบคลังกฎหมายฯ).
 *  Comes from the Bearer token issued at login (see {@link th.ac.ipm.auth.config.SessionUserConfig}) or the
 *  Google session, never from a name or role sent by the browser. */
public record CurrentUser(String id, String name, String role) {
    public static final String ADMIN = "Admin";
    public static final String VERIFIER = "Verifier";
    public static final String FARMER = "Farmer";
    public static final String PUBLIC = "Public";

    /** Request attribute set by SessionUserConfig when the Bearer token is valid. */
    public static final String ATTRIBUTE = CurrentUser.class.getName();

    public static CurrentUser from(HttpServletRequest request) {
        if (request.getAttribute(ATTRIBUTE) instanceof CurrentUser user) return user;
        if (request.getUserPrincipal() instanceof OidcUser user) {
            String id = user.getAttribute("app_id");
            String name = user.getAttribute("app_name");
            String role = user.getAttribute("app_role");
            if (id != null && name != null && !name.isBlank() && role != null && validRole(role)) {
                return new CurrentUser(id, name.trim(), role);
            }
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "กรุณาเข้าสู่ระบบก่อนใช้งาน");
    }

    private static boolean validRole(String role) {
        return ADMIN.equals(role) || VERIFIER.equals(role) || FARMER.equals(role) || PUBLIC.equals(role);
    }

    /** Allowed when the user has one of these roles (the frontend permission tables of each subsystem). */
    public CurrentUser require(String... roles) {
        if (!has(roles)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "คุณไม่มีสิทธิ์ใช้งานส่วนนี้");
        }
        return this;
    }

    public boolean has(String... roles) {
        for (String r : roles) if (r.equals(role)) return true;
        return false;
    }
}
