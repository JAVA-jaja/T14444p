package th.ac.ipm.auth.service;

import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

/** Password rules and hashing shared by sign-in, registration and user administration. */
public final class Passwords {
    private static final BCryptPasswordEncoder BCRYPT = new BCryptPasswordEncoder();
    private Passwords() { }

    public static String hash(String password) {
        if (password == null || password.length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "รหัสผ่านต้องมีอย่างน้อย 8 ตัวอักษร");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) { // BCrypt limit
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "รหัสผ่านยาวเกินไป");
        }
        return BCRYPT.encode(password);
    }

    public static boolean matches(String password, String hash) {
        return password != null && hash != null && BCRYPT.matches(password, hash);
    }
}
