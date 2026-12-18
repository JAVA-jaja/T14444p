package th.ac.ipm.auth.users;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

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
    @DisplayName("TC-01 สร้างบัญชีและปรับรูปแบบอีเมล")
    void createsAccountWithNormalizedEmail() {
        UserAccount result = service.create(new AccountInput("  สมใจ  ", "USER@EXAMPLE.ORG", "0812345678", "เชียงใหม่", "Farmer", null), "admin");

        assertEquals("สมใจ", result.name);
        assertEquals("user@example.org", result.email);
        assertEquals("active", result.status);
        assertNotNull(result.id);
        verify(mongo).insert(same(result));
    }

    @Test
    @DisplayName("TC-02 ปฏิเสธการสร้างบัญชีเมื่ออีเมลซ้ำ")
    void rejectsDuplicateEmail() {
        when(mongo.exists(any(Query.class), eq(UserAccount.class))).thenReturn(true);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.create(new AccountInput("สมใจ", "user@example.org", "", "", "Farmer", null), "admin"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(mongo, never()).insert(any(UserAccount.class));
    }

    @Test
    @DisplayName("TC-03 แก้ไขข้อมูลบัญชีเดิม")
    void updatesAccountDetails() {
        UserAccount existing = account();
        when(mongo.findById("U-0001", UserAccount.class, "user_accounts")).thenReturn(existing);
        when(mongo.find(any(Query.class), eq(UserAccount.class), eq("user_accounts"))).thenReturn(List.of());

        UserAccount result = service.update("U-0001", new AccountInput("ชื่อใหม่", "new@example.org", "0899999999", "ลำพูน", "Farmer", null), ADMIN);

        assertSame(existing, result);
        assertEquals("ชื่อใหม่", result.name);
        assertEquals("new@example.org", result.email);
        assertEquals("ลำพูน", result.address);
        verify(mongo).save(same(existing));
    }

    @Test
    @DisplayName("TC-04 แก้ไขข้อมูลติดต่อในโปรไฟล์")
    void updatesProfileContactDetails() {
        UserAccount existing = account();
        when(mongo.findById("U-0001", UserAccount.class, "user_accounts")).thenReturn(existing);

        UserAccount result = service.updateProfile("U-0001", new ProfileInput("สมใจ", "USER@EXAMPLE.ORG", "0899999999", "ลำพูน"));

        assertEquals("user@example.org", result.email);
        assertEquals("0899999999", result.phone);
        assertEquals("ลำพูน", result.address);
        verify(mongo).save(same(existing));
    }

    @Test
    @DisplayName("TC-05 ปฏิเสธการแก้โปรไฟล์เมื่ออีเมลไม่ถูกต้อง")
    void rejectsInvalidProfileEmail() {
        when(mongo.findById("U-0001", UserAccount.class, "user_accounts")).thenReturn(account());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.updateProfile("U-0001", new ProfileInput("สมใจ", "invalid", "", "")));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(mongo, never()).save(any(UserAccount.class));
    }

    private static UserAccount account() {
        UserAccount user = new UserAccount();
        user.id = "U-0001";
        user.name = "สมใจ";
        user.email = "user@example.org";
        user.role = "Farmer";
        return user;
    }

    @Test
    @DisplayName("TC-06 เรียงรายชื่อผู้ใช้งานตามชื่อ")
    void listsAccountsByName() {
        UserAccount first = account();
        first.name = "B";
        UserAccount second = account();
        second.name = "A";
        when(mongo.findAll(UserAccount.class, "user_accounts")).thenReturn(List.of(first, second));

        assertEquals(List.of(second, first), service.list());
    }

    @Test
    @DisplayName("TC-07 ไม่พบข้อมูลบัญชีที่ต้องการแก้ไข")
    void reportsMissingAccountOnUpdate() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.update("U-9999", new AccountInput("สมใจ", "user@example.org", "", "", "Farmer", null), ADMIN));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(mongo, never()).save(any(UserAccount.class));
    }

    @Test
    @DisplayName("TC-08 ไม่พบโปรไฟล์ที่ต้องการแก้ไข")
    void reportsMissingProfile() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.updateProfile("U-9999", new ProfileInput("สมใจ", "user@example.org", "", "")));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(mongo, never()).save(any(UserAccount.class));
    }
}
