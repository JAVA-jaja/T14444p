package th.ac.ipm.auth.users;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.platform.CurrentUser;
import th.ac.ipm.auth.platform.master.SupportRequest;
import th.ac.ipm.auth.platform.master.UserAccount;
import th.ac.ipm.auth.service.AuthService;
import th.ac.ipm.auth.service.TokenSessionStore;
import th.ac.ipm.auth.users.UserAdminService.AccountInput;
import th.ac.ipm.auth.users.UserAdminService.ProfileInput;
import th.ac.ipm.testsupport.TestResultTable;

class UserManagementTest {
    @RegisterExtension static final TestResultTable results = new TestResultTable();
    private static final CurrentUser ADMIN = new CurrentUser("U-0100", "admin", CurrentUser.ADMIN);
    private MongoTemplate mongo;
    private UserAdminService service;

    @BeforeEach
    void setUp() {
        mongo = mock(MongoTemplate.class);
        service = new UserAdminService(mongo, mock(TokenSessionStore.class), mock(AuthService.class));
    }

    @Test @DisplayName("TC-01 ดูรายชื่อบัญชี")
    void listsAccountsByName() {
        UserAccount a = account("A"), b = account("B");
        when(mongo.findAll(UserAccount.class, "user_accounts")).thenReturn(List.of(b, a));
        assertEquals(List.of(a, b), service.list());
    }

    @Test @DisplayName("TC-02 สร้างบัญชี")
    void createsAccountWithNormalizedEmail() {
        UserAccount result = service.create(
                new AccountInput(" สมใจ ", "USER@EXAMPLE.ORG", "0812345678", "เชียงใหม่", "Farmer", null), "admin");
        assertEquals("สมใจ", result.name);
        assertEquals("user@example.org", result.email);
        verify(mongo).insert(same(result));
    }

    @Test @DisplayName("TC-03 แก้ไขบัญชี")
    void updatesAccountDetails() {
        UserAccount existing = account("สมใจ");
        when(mongo.findById("U-0001", UserAccount.class, "user_accounts")).thenReturn(existing);
        when(mongo.find(any(Query.class), eq(UserAccount.class), eq("user_accounts"))).thenReturn(List.of());
        UserAccount result = service.update("U-0001",
                new AccountInput("ชื่อใหม่", "new@example.org", "0899999999", "ลำพูน", "Farmer", null), ADMIN);
        assertEquals("ชื่อใหม่", result.name);
        assertEquals("new@example.org", result.email);
        verify(mongo).save(existing);
    }

    @Test @DisplayName("TC-04 ดูข้อมูลส่วนตัว")
    void loadsProfile() {
        UserAccount existing = account("สมใจ");
        when(mongo.findById("U-0001", UserAccount.class, "user_accounts")).thenReturn(existing);
        assertSame(existing, service.profile("U-0001"));
        assertEquals("สมใจ", existing.name);
    }

    @Test @DisplayName("TC-05 แก้ไขข้อมูลส่วนตัว")
    void updatesProfileContactDetails() {
        UserAccount existing = account("สมใจ");
        when(mongo.findById("U-0001", UserAccount.class, "user_accounts")).thenReturn(existing);
        UserAccount result = service.updateProfile("U-0001",
                new ProfileInput("สมใจ", "USER@EXAMPLE.ORG", "0899999999", "ลำพูน"));
        assertEquals("0899999999", result.phone);
        assertEquals("ลำพูน", result.address);
        verify(mongo).save(existing);
    }

    @Test @DisplayName("TC-06 ส่งรายการแจ้งปัญหา")
    void createsSupportRequest() {
        when(mongo.insert(any(SupportRequest.class), eq("support_requests"))).thenAnswer(call -> call.getArgument(0));
        SupportRequest result = new SupportRequestController(mongo).create(
                new SupportRequestController.CreateRequest("สมใจ", "user@example.org", "plant-data", "ข้อมูลพืชแสดงไม่ครบ"));
        assertEquals("plant-data", result.category);
        assertEquals("ข้อมูลพืชแสดงไม่ครบ", result.details);
        verify(mongo).insert(same(result), eq("support_requests"));
    }

    @Test @DisplayName("TC-07 รายชื่อบัญชีว่าง")
    void listsNoAccounts() {
        when(mongo.findAll(UserAccount.class, "user_accounts")).thenReturn(List.of());
        assertTrue(service.list().isEmpty());
    }

    @Test @DisplayName("TC-08 อีเมลบัญชีซ้ำ")
    void rejectsDuplicateEmail() {
        when(mongo.exists(any(Query.class), eq(UserAccount.class))).thenReturn(true);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.create(new AccountInput("สมใจ", "user@example.org", "", "", "Farmer", null), "admin"));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(mongo, never()).insert(any(UserAccount.class));
    }

    @Test @DisplayName("TC-09 ชื่อบัญชีว่าง")
    void rejectsBlankAccountName() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.create(new AccountInput(" ", "user@example.org", "", "", "Farmer", null), "admin"));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(mongo, never()).insert(any(UserAccount.class));
    }

    @Test @DisplayName("TC-10 ไม่พบบัญชีที่จะแก้ไข")
    void reportsMissingAccountOnUpdate() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.update("U-9999", new AccountInput("สมใจ", "user@example.org", "", "", "Farmer", null), ADMIN));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(mongo, never()).save(any(UserAccount.class));
    }

    @Test @DisplayName("TC-11 ไม่พบข้อมูลส่วนตัว")
    void reportsMissingProfile() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.profile("U-9999"));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test @DisplayName("TC-12 อีเมลโปรไฟล์ไม่ถูกต้อง")
    void rejectsInvalidProfileEmail() {
        when(mongo.findById("U-0001", UserAccount.class, "user_accounts")).thenReturn(account("สมใจ"));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.updateProfile("U-0001", new ProfileInput("สมใจ", "invalid", "", "")));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(mongo, never()).save(any(UserAccount.class));
    }

    @Test @DisplayName("TC-13 ประเภทแจ้งปัญหาไม่ถูกต้อง")
    void rejectsUnknownSupportCategory() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> new SupportRequestController(mongo).create(new SupportRequestController.CreateRequest(
                        "สมใจ", "user@example.org", "unknown", "ข้อมูลพืชแสดงไม่ครบ")));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(mongo, never()).insert(any(SupportRequest.class), eq("support_requests"));
    }

    private UserAccount account(String name) {
        UserAccount user = new UserAccount();
        user.id = "U-0001"; user.name = name; user.email = "user@example.org";
        return user;
    }
}

