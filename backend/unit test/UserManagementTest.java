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

    private UserAccount account(String name) {
        UserAccount user = new UserAccount();
        user.id = "U-0001"; user.name = name; user.email = "user@example.org";
        return user;
    }
}

