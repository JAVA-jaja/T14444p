package th.ac.ipm.auth.users;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import th.ac.ipm.auth.platform.CurrentUser;
import th.ac.ipm.auth.platform.master.UserAccount;
import th.ac.ipm.auth.platform.master.UserAuditEntry;

@RestController
@RequestMapping("/api/users")
public class UserAdminController {
    private final UserAdminService service;
    public UserAdminController(UserAdminService service) { this.service = service; }
    private static CurrentUser admin(HttpServletRequest r) { return CurrentUser.from(r).require(CurrentUser.ADMIN); }
    @GetMapping public List<UserAccount> list(HttpServletRequest r) { admin(r); return service.list(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public UserAccount create(@RequestBody UserAdminService.AccountInput b,HttpServletRequest r) { return service.create(b,admin(r).name()); }
    @PutMapping("/{id}") public UserAccount update(@PathVariable String id,@RequestBody UserAdminService.AccountInput b,HttpServletRequest r) { return service.update(id,b,admin(r)); }
    @PatchMapping("/{id}/status") public UserAccount status(@PathVariable String id,@RequestBody UserAdminService.StatusInput b,HttpServletRequest r) { return service.status(id,b,admin(r)); }
    @GetMapping("/roles") public Map<String,List<String>> access(HttpServletRequest r) { admin(r); return service.access(); }
    @PutMapping("/roles") public Map<String,List<String>> saveAccess(@RequestBody Map<String,List<String>> b,HttpServletRequest r) { return service.saveAccess(b,admin(r).name()); }
    @GetMapping("/audit") public List<UserAuditEntry> audit(HttpServletRequest r) { admin(r); return service.audit(); }
    @GetMapping("/me") public UserAccount me(HttpServletRequest r) { return service.profile(CurrentUser.from(r).id()); }
    @PutMapping("/me/password") @ResponseStatus(HttpStatus.NO_CONTENT) public void changePassword(@RequestBody UserAdminService.PasswordInput b,HttpServletRequest r) { service.changePassword(CurrentUser.from(r).id(),b); }
    @PutMapping("/me") public UserAccount updateMe(@RequestBody UserAdminService.ProfileInput b,HttpServletRequest r) { return service.updateProfile(CurrentUser.from(r).id(),b); }
}
