package th.ac.ipm.auth.config;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.platform.CurrentUser;
import th.ac.ipm.auth.service.TokenSessionStore;

class SessionUserFilterTest {
    @SuppressWarnings("unchecked")
    private final TokenSessionStore sessions = new TokenSessionStore(mock(ObjectProvider.class));

    private CurrentUser call(String token) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users");
        if (token != null) request.addHeader("Authorization", "Bearer " + token);
        request.addHeader("X-User-Name", "someone"); // forged: must never count
        request.addHeader("X-User-Role", "Admin");
        new SessionUserConfig.SessionUserFilter(sessions).doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
        return CurrentUser.from(request);
    }
    private void refused(String token) {
        assertEquals(401, assertThrows(ResponseStatusException.class, () -> call(token)).getStatusCode().value());
    }

    @Test
    void identityComesFromTheTokenNotFromForgedHeaders() throws Exception {
        sessions.create("t1", "U-0003", "ประยูร ทำนาดี", "Farmer", false);
        assertEquals(new CurrentUser("U-0003", "ประยูร ทำนาดี", "Farmer"), call("t1"));
    }

    @Test
    void headersAloneUnknownAndLoggedOutTokensAreRefused() {
        refused(null);
        refused("demo-123");
        sessions.create("t2", "U-0001", "admin", "Admin", false);
        sessions.revoke("t2");
        refused("t2");
    }
}
