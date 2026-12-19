package th.ac.ipm.auth.controller;

import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import th.ac.ipm.auth.dto.LoginRequest;
import th.ac.ipm.auth.dto.LoginResponse;
import th.ac.ipm.auth.service.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) { this.authService = authService; }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        authService.logout(authorization);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/google/session")
    public Map<String, String> googleSession(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof OidcUser user)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "ไม่พบเซสชัน Google กรุณาเข้าสู่ระบบใหม่");
        }
        String name = String.valueOf(user.getAttribute("app_name"));
        String role = String.valueOf(user.getAttribute("app_role"));
        return Map.of(
                "token", authService.issueGoogleToken(String.valueOf(user.getAttribute("app_id")), name, role),
                "name", name,
                "email", String.valueOf(user.getAttribute("app_email")),
                "role", role);
    }
}
