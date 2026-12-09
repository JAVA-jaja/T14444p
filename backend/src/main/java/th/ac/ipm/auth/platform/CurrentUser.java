package th.ac.ipm.auth.platform;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Who is calling and with which role (shared by ระบบตรวจสอบข้อกำหนดฯ and ระบบคลังกฎหมายฯ).
 *  TEMPORARY (development only): the team's login does not yet say who the user is or which role they have,
 *  so the frontend sends X-User-Name (URL-encoded) and X-User-Role. These headers can be forged.
 *  When ระบบจัดการผู้ใช้งานและสิทธิ์เข้าถึง can resolve the Bearer token, change only {@link #from}. */
public record CurrentUser(String name, String role) {
    public static final String ADMIN = "Admin";
    public static final String VERIFIER = "Verifier";
    public static final String FARMER = "Farmer";
    public static final String PUBLIC = "Public";

    public static CurrentUser from(HttpServletRequest request) {
        if (request.getUserPrincipal() instanceof OidcUser user) {
            String name = user.getAttribute("app_name");
            String role = user.getAttribute("app_role");
            if (name != null && !name.isBlank() && role != null && validRole(role)) {
                return new CurrentUser(name.trim(), role);
            }
            String grantedRole = user.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .filter(authority -> authority.startsWith("APP_ROLE_"))
                    .map(authority -> authority.substring("APP_ROLE_".length()))
                    .filter(CurrentUser::validRole)
                    .findFirst().orElse(null);
            String oidcName = user.getAttribute("name");
            if (oidcName != null && grantedRole != null) return new CurrentUser(oidcName.trim(), grantedRole);
        }
        String name = request.getHeader("X-User-Name");
        String role = request.getHeader("X-User-Role");
        if (name == null || name.isBlank() || role == null || role.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "กรุณาเข้าสู่ระบบก่อนใช้งาน");
        }
        return new CurrentUser(URLDecoder.decode(name, StandardCharsets.UTF_8).trim(), role.trim());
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
