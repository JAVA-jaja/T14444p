package th.ac.ipm.auth.users;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.platform.CurrentUser;
import th.ac.ipm.auth.platform.master.UserAccount;
import th.ac.ipm.auth.service.AuthService;
import th.ac.ipm.auth.service.TokenSessionStore;
import th.ac.ipm.auth.users.UserAdminService.AccountInput;
import th.ac.ipm.auth.users.UserAdminService.ProfileInput;
import th.ac.ipm.testsupport.TestResultTable;

class UserManagementTest {
    private static final CurrentUser ADMIN = new CurrentUser("U-0100", "admin", CurrentUser.ADMIN);
    private MongoTemplate mongo;
    private UserAdminService service;

    @BeforeEach
    void setUp() {
        mongo = mock(MongoTemplate.class);
        service = new UserAdminService(mongo, mock(TokenSessionStore.class), mock(AuthService.class));
    }

    @Test
    @DisplayName("TC-01 à¸ªà¸£à¹‰à¸²à¸‡à¸šà¸±à¸à¸Šà¸µà¹à¸¥à¸°à¸›à¸£à¸±à¸šà¸£à¸¹à¸›à¹à¸šà¸šà¸­à¸µà¹€à¸¡à¸¥")
    void createsAccountWithNormalizedEmail() {
        UserAccount result = service.create(new AccountInput("  à¸ªà¸¡à¹ƒà¸ˆ  ", "USER@EXAMPLE.ORG", "0812345678", "à¹€à¸Šà¸µà¸¢à¸‡à¹ƒà¸«à¸¡à¹ˆ", "Farmer", null), "admin");

        assertEquals("à¸ªà¸¡à¹ƒà¸ˆ", result.name);
        assertEquals("user@example.org", result.email);
        verify(mongo).insert(same(result));
    }

    @Test
    @DisplayName("TC-02 à¸›à¸à¸´à¹€à¸ªà¸˜à¸à¸²à¸£à¸ªà¸£à¹‰à¸²à¸‡à¸šà¸±à¸à¸Šà¸µà¹€à¸¡à¸·à¹ˆà¸­à¸­à¸µà¹€à¸¡à¸¥à¸‹à¹‰à¸³")
    void rejectsDuplicateEmail() {
        when(mongo.exists(any(Query.class), eq(UserAccount.class))).thenReturn(true);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.create(new AccountInput("à¸ªà¸¡à¹ƒà¸ˆ", "user@example.org", "", "", "Farmer", null), "admin"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(mongo, never()).insert(any(UserAccount.class));
    }

    @Test
    @DisplayName("TC-03 à¹à¸à¹‰à¹„à¸‚à¸‚à¹‰à¸­à¸¡à¸¹à¸¥à¸šà¸±à¸à¸Šà¸µà¹€à¸”à¸´à¸¡")
    void updatesAccountDetails() {
        UserAccount existing = account("à¸ªà¸¡à¹ƒà¸ˆ");
        when(mongo.findById("U-0001", UserAccount.class, "user_accounts")).thenReturn(existing);
        when(mongo.find(any(Query.class), eq(UserAccount.class), eq("user_accounts"))).thenReturn(List.of());

        UserAccount result = service.update("U-0001", new AccountInput("à¸Šà¸·à¹ˆà¸­à¹ƒà¸«à¸¡à¹ˆ", "new@example.org", "0899999999", "à¸¥à¸³à¸žà¸¹à¸™", "Farmer", null), ADMIN);

        assertSame(existing, result);
        assertEquals("à¸Šà¸·à¹ˆà¸­à¹ƒà¸«à¸¡à¹ˆ", result.name);
        assertEquals("new@example.org", result.email);
        verify(mongo).save(existing);
    }

    @Test
    @DisplayName("TC-04 à¹‚à¸«à¸¥à¸”à¹‚à¸›à¸£à¹„à¸Ÿà¸¥à¹Œ")
    void loadsProfile() {
        UserAccount existing = account("à¸ªà¸¡à¹ƒà¸ˆ");
        when(mongo.findById("U-0001", UserAccount.class, "user_accounts")).thenReturn(existing);

        assertSame(existing, service.profile("U-0001"));
    }

    @Test
    @DisplayName("TC-05 à¹à¸à¹‰à¹„à¸‚à¸‚à¹‰à¸­à¸¡à¸¹à¸¥à¸•à¸´à¸”à¸•à¹ˆà¸­à¹ƒà¸™à¹‚à¸›à¸£à¹„à¸Ÿà¸¥à¹Œ")
    void updatesProfileContactDetails() {
        UserAccount existing = account("สมใจ");
        when(mongo.findById("U-0001", UserAccount.class, "user_accounts")).thenReturn(existing);

        UserAccount result = service.updateProfile("U-0001", new ProfileInput("à¸ªà¸¡à¹ƒà¸ˆ", "USER@EXAMPLE.ORG", "0899999999", "à¸¥à¸³à¸žà¸¹à¸™"));

        assertEquals("user@example.org", result.email);
        assertEquals("0899999999", result.phone);
        assertEquals("à¸¥à¸³à¸žà¸¹à¸™", result.address);
        verify(mongo).save(existing);
    }

    @Test
    @DisplayName("TC-06 à¸›à¸à¸´à¹€à¸ªà¸˜à¹‚à¸›à¸£à¹„à¸Ÿà¸¥à¹Œà¹€à¸¡à¸·à¹ˆà¸­à¸­à¸µà¹€à¸¡à¸¥à¹„à¸¡à¹ˆà¸–à¸¹à¸à¸•à¹‰à¸­à¸‡")
    void rejectsInvalidProfileEmail() {
        when(mongo.findById("U-0001", UserAccount.class, "user_accounts")).thenReturn(account("สมใจ"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.updateProfile("U-0001", new ProfileInput("à¸ªà¸¡à¹ƒà¸ˆ", "invalid", "", "")));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(mongo, never()).save(any(UserAccount.class));
    }

    @Test
    @DisplayName("TC-07 à¹€à¸£à¸µà¸¢à¸‡à¸£à¸²à¸¢à¸Šà¸·à¹ˆà¸­à¸œà¸¹à¹‰à¹ƒà¸Šà¹‰à¸•à¸²à¸¡à¸Šà¸·à¹ˆà¸­")
    void listsAccountsByName() {
        UserAccount first = account("B");
        UserAccount second = account("A");
        when(mongo.findAll(UserAccount.class, "user_accounts")).thenReturn(List.of(first, second));

        assertEquals(List.of(second, first), service.list());
    }

    @Test
    @DisplayName("TC-08 à¹à¸ˆà¹‰à¸‡à¹€à¸¡à¸·à¹ˆà¸­à¹„à¸¡à¹ˆà¸žà¸šà¸šà¸±à¸à¸Šà¸µà¸—à¸µà¹ˆà¸•à¹‰à¸­à¸‡à¸à¸²à¸£à¹à¸à¹‰à¹„à¸‚")
    void reportsMissingAccountOnUpdate() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.update("U-9999", new AccountInput("à¸ªà¸¡à¹ƒà¸ˆ", "user@example.org", "", "", "Farmer", null), ADMIN));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(mongo, never()).save(any(UserAccount.class));
    }

    @Test
    @DisplayName("TC-09 à¹à¸ˆà¹‰à¸‡à¹€à¸¡à¸·à¹ˆà¸­à¹„à¸¡à¹ˆà¸žà¸šà¹‚à¸›à¸£à¹„à¸Ÿà¸¥à¹Œà¸—à¸µà¹ˆà¸•à¹‰à¸­à¸‡à¸à¸²à¸£à¹à¸à¹‰à¹„à¸‚")
    void reportsMissingProfile() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.updateProfile("U-9999", new ProfileInput("à¸ªà¸¡à¹ƒà¸ˆ", "user@example.org", "", "")));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(mongo, never()).save(any(UserAccount.class));
    }

    private UserAccount account(String name) {
        UserAccount user = new UserAccount();
        user.id = "U-0001";
        user.name = name;
        user.email = "user@example.org";
        return user;
    }
}