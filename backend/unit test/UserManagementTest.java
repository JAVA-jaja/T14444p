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
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.platform.master.UserAccount;
import th.ac.ipm.auth.users.UserAdminService.AccountInput;
import th.ac.ipm.auth.users.UserAdminService.ProfileInput;
import th.ac.ipm.testsupport.TestResultTable;

class UserManagementTest {
    @RegisterExtension
    static final TestResultTable results = new TestResultTable();

    private MongoTemplate mongo;
    private UserAdminService service;

    @BeforeEach
    void setUp() {
        mongo = mock(MongoTemplate.class);
        service = new UserAdminService(mongo);
    }

    @Test
    @DisplayName("TC-01 สร้างบัญชีและปรับรูปแบบอีเมล")
    void createsAccountWithNormalizedEmail() {
        UserAccount result = service.create(
                new AccountInput("  สมใจ  ", "USER@EXAMPLE.ORG", "0812345678", "เชียงใหม่", "Farmer"), "admin");

        assertEquals("สมใจ", result.name);
        assertEquals("user@example.org", result.email);
        verify(mongo).insert(same(result));
    }

    @Test
    @DisplayName("TC-02 ปฏิเสธการสร้างบัญชีเมื่ออีเมลซ้ำ")
    void rejectsDuplicateEmail() {
        when(mongo.exists(any(Query.class), eq(UserAccount.class))).thenReturn(true);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.create(new AccountInput("สมใจ", "user@example.org", "", "", "Farmer"), "admin"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(mongo, never()).insert(any(UserAccount.class));
    }

    @Test
    @DisplayName("TC-03 แก้ไขข้อมูลบัญชีเดิม")
    void updatesAccountDetails() {
        UserAccount existing = account("สมใจ");
        when(mongo.findById("U-0001", UserAccount.class, "user_accounts")).thenReturn(existing);
        when(mongo.find(any(Query.class), eq(UserAccount.class), eq("user_accounts"))).thenReturn(List.of());

        UserAccount result = service.update("U-0001",
                new AccountInput("ชื่อใหม่", "new@example.org", "0899999999", "ลำพูน", "Farmer"), "admin");

        assertSame(existing, result);
        assertEquals("ชื่อใหม่", result.name);
        assertEquals("new@example.org", result.email);
        verify(mongo).save(existing);
    }

    @Test
    @DisplayName("TC-04 โหลดโปรไฟล์")
    void loadsProfile() {
        UserAccount existing = account("สมใจ");
        when(mongo.findOne(any(Query.class), eq(UserAccount.class), eq("user_accounts"))).thenReturn(existing);

        assertSame(existing, service.profile("สมใจ"));
    }

    @Test
    @DisplayName("TC-05 แก้ไขข้อมูลติดต่อในโปรไฟล์")
    void updatesProfileContactDetails() {
        UserAccount existing = account("สมใจ");
        when(mongo.findOne(any(Query.class), eq(UserAccount.class), eq("user_accounts"))).thenReturn(existing);

        UserAccount result = service.updateProfile("สมใจ",
                new ProfileInput("สมใจ", "USER@EXAMPLE.ORG", "0899999999", "ลำพูน"));

        assertEquals("user@example.org", result.email);
        assertEquals("0899999999", result.phone);
        assertEquals("ลำพูน", result.address);
        verify(mongo).save(existing);
    }

    @Test
    @DisplayName("TC-06 ปฏิเสธโปรไฟล์เมื่ออีเมลไม่ถูกต้อง")
    void rejectsInvalidProfileEmail() {
        when(mongo.findOne(any(Query.class), eq(UserAccount.class), eq("user_accounts"))).thenReturn(account("สมใจ"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.updateProfile("สมใจ", new ProfileInput("สมใจ", "invalid", "", "")));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(mongo, never()).save(any(UserAccount.class));
    }

    @Test
    @DisplayName("TC-07 เรียงรายชื่อผู้ใช้ตามชื่อ")
    void listsAccountsByName() {
        UserAccount first = account("B");
        UserAccount second = account("A");
        when(mongo.findAll(UserAccount.class, "user_accounts")).thenReturn(List.of(first, second));

        assertEquals(List.of(second, first), service.list());
    }

    @Test
    @DisplayName("TC-08 แจ้งเมื่อไม่พบบัญชีที่ต้องการแก้ไข")
    void reportsMissingAccountOnUpdate() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.update("U-9999", new AccountInput("สมใจ", "user@example.org", "", "", "Farmer"), "admin"));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(mongo, never()).save(any(UserAccount.class));
    }

    @Test
    @DisplayName("TC-09 แจ้งเมื่อไม่พบโปรไฟล์ที่ต้องการแก้ไข")
    void reportsMissingProfile() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.updateProfile("ไม่พบ", new ProfileInput("สมใจ", "user@example.org", "", "")));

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
