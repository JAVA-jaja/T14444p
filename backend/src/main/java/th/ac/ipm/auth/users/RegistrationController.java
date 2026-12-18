package th.ac.ipm.auth.users;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import th.ac.ipm.auth.dto.RegisterRequest;

/** Public sign-up page. The new user then signs in through POST /api/auth/login. */
@RestController
@RequestMapping("/api/auth/register")
public class RegistrationController {
    private final UserAdminService users;
    public RegistrationController(UserAdminService users) { this.users = users; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@RequestBody RegisterRequest request) { users.register(request); }
}
