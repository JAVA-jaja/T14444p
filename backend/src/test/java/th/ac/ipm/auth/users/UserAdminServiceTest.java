package th.ac.ipm.auth.users;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.dto.LoginRequest;
import th.ac.ipm.auth.dto.RegisterRequest;
import th.ac.ipm.auth.platform.CurrentUser;
import th.ac.ipm.auth.platform.master.UserAccount;
import th.ac.ipm.auth.service.AuthService;
import th.ac.ipm.auth.service.TokenSessionStore;

class UserAdminServiceTest {
    private static final CurrentUser ADMIN = new CurrentUser("U-0001", "admin", "Admin");
    private final MongoTemplate mongo = mock(MongoTemplate.class);
    private TokenSessionStore sessions;
    private AuthService auth;
    private UserAdminService users;
    private final UserAccount farmer = account("U-0003", "farmer@t14.test", "Farmer");

    private static UserAccount account(String id, String email, String role) {
        UserAccount u = new UserAccount(); u.id = id; u.name = id; u.email = email; u.role = role; return u;
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        ObjectProvider<MongoTemplate> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(mongo);
        sessions = new TokenSessionStore(provider);
        auth = new AuthService(sessions, provider);
        ReflectionTestUtils.setField(auth, "testAccountsEnabled", true);
        ReflectionTestUtils.setField(auth, "configuredUsername", "admin");
        ReflectionTestUtils.setField(auth, "configuredPassword", "pw");
        users = new UserAdminService(mongo, sessions, auth);
        when(mongo.findOne(any(Query.class), eq(UserAccount.class), eq("user_accounts"))).thenReturn(farmer);
        when(mongo.findById("U-0003", UserAccount.class, "user_accounts")).thenReturn(farmer);
        when(mongo.findById("U-0001", UserAccount.class, "user_accounts")).thenReturn(account("U-0001", "admin@t14.test", "Admin"));
    }

    private static int refused(org.junit.jupiter.api.function.Executable call) {
        return assertThrows(ResponseStatusException.class, call).getStatusCode().value();
    }
    private String login(String password) { return auth.login(new LoginRequest("farmer@t14.test", password, false)).token(); }

    @Test
    void changedPasswordReplacesTheTestPasswordAndSignsOutOtherDevices() {
        String token = login("FarmerT14!2026");
        assertEquals(400, refused(() -> users.changePassword("U-0003", new UserAdminService.PasswordInput("wrong", "new-password"))));

        users.changePassword("U-0003", new UserAdminService.PasswordInput("FarmerT14!2026", "new-password"));

        assertTrue(sessions.findValid(token).isEmpty());
        assertEquals(401, refused(() -> login("FarmerT14!2026")));
        assertNotNull(login("new-password"));
    }

    @Test
    void suspendingTakesEffectAtOnce() {
        String token = login("FarmerT14!2026");
        users.status("U-0003", new UserAdminService.StatusInput("suspended", "x"), ADMIN);
        assertTrue(sessions.findValid(token).isEmpty());
        assertEquals(401, refused(() -> login("FarmerT14!2026")));
    }

    @Test
    void changingTheEmailDoesNotLetTheOldTestEmailSkipASuspension() {
        farmer.email = "new@t14.test"; farmer.status = "suspended";
        when(mongo.findOne(any(Query.class), eq(UserAccount.class), eq("user_accounts"))).thenReturn(null);
        assertEquals(401, refused(() -> login("FarmerT14!2026")));
    }

    @Test
    void adminCannotLockThemselvesOut() {
        assertEquals(409, refused(() -> users.status("U-0001", new UserAdminService.StatusInput("suspended", ""), ADMIN)));
        assertEquals(409, refused(() -> users.update("U-0001", new UserAdminService.AccountInput("a", "a@t14.test", "", "", "Public", null), ADMIN)));
    }

    @Test
    void selfRegistrationCannotChooseAStaffRoleOrAShortPassword() {
        assertEquals(400, refused(() -> users.register(new RegisterRequest("a", "a@x.test", "password1", "Admin"))));
        assertEquals(400, refused(() -> users.register(new RegisterRequest("a", "a@x.test", "short", "Farmer"))));
        assertEquals("Farmer", users.register(new RegisterRequest("a", "a@x.test", "password1", "Farmer")).role);
    }

    @Test
    void passwordHashIsNeverSentToTheBrowser() throws Exception {
        farmer.passwordHash = "secret-hash";
        assertFalse(new ObjectMapper().registerModule(new JavaTimeModule()).writeValueAsString(farmer).contains("secret-hash"));
    }
}
