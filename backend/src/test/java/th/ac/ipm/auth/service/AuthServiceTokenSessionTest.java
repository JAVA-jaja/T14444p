package th.ac.ipm.auth.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.certificate.exception.CertException;
import th.ac.ipm.auth.certificate.security.CertUserPrincipal;
import th.ac.ipm.auth.certificate.security.DefaultCertAuthResolver;
import th.ac.ipm.auth.dto.LoginRequest;
import th.ac.ipm.auth.dto.LoginResponse;
import th.ac.ipm.auth.plant.exception.PlantException;
import th.ac.ipm.auth.plant.security.DefaultPlantAuthResolver;
import th.ac.ipm.auth.plant.security.PlantOfficerPrincipal;
import th.ac.ipm.auth.platform.master.UserAccount;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceTokenSessionTest {

    @SuppressWarnings("unchecked")
    private ObjectProvider<MongoTemplate> emptyProvider() {
        return mock(ObjectProvider.class);
    }

    private AuthService newAuthService(TokenSessionStore store, MongoTemplate mongo) {
        @SuppressWarnings("unchecked")
        ObjectProvider<MongoTemplate> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(mongo);
        AuthService service = new AuthService(store, provider);
        ReflectionTestUtils.setField(service, "testAccountsEnabled", true);
        ReflectionTestUtils.setField(service, "configuredUsername", "admin");
        ReflectionTestUtils.setField(service, "configuredPassword", "adminT14");
        return service;
    }

    @Test
    void loginIssuesServerSessionValidatedByPlantAndCertResolvers() {
        TokenSessionStore store = new TokenSessionStore(emptyProvider());
        AuthService authService = newAuthService(store, null);
        DefaultPlantAuthResolver plantResolver = new DefaultPlantAuthResolver(store);
        DefaultCertAuthResolver certResolver = new DefaultCertAuthResolver(store);

        LoginResponse verifierRes = authService.login(new LoginRequest("verifier@t14.test", "VerifierT14!2026", false));
        assertEquals("Bearer", verifierRes.tokenType());
        assertEquals("Verifier", verifierRes.role());
        assertNotNull(verifierRes.token());
        assertTrue(store.findValid(verifierRes.token()).isPresent());

        PlantOfficerPrincipal officer = plantResolver.requireVerifier("Bearer " + verifierRes.token());
        assertEquals("U-0002", officer.userId());
        assertEquals("Verifier", officer.role());

        LoginResponse farmerRes = authService.login(new LoginRequest("farmer@t14.test", "FarmerT14!2026", false));
        assertEquals("Farmer", farmerRes.role());

        PlantException plantForbidden = assertThrows(
                PlantException.class,
                () -> plantResolver.requireVerifier("Bearer " + farmerRes.token())
        );
        assertEquals(HttpStatus.FORBIDDEN, plantForbidden.getStatus());

        CertUserPrincipal farmerPrincipal = certResolver.requireFarmer("Bearer " + farmerRes.token());
        assertEquals("U-0003", farmerPrincipal.userId());
        assertEquals("ประยูร ทำนาดี", farmerPrincipal.name());

        LoginResponse adminRes = authService.login(new LoginRequest("admin@t14.test", "AdminT14!2026", false));
        CertException certAdminForbidden = assertThrows(
                CertException.class,
                () -> certResolver.requireFarmer("Bearer " + adminRes.token())
        );
        assertEquals(HttpStatus.FORBIDDEN, certAdminForbidden.getStatus());

        // Logout revokes token immediately
        authService.logout("Bearer " + verifierRes.token());
        assertFalse(store.findValid(verifierRes.token()).isPresent());
        PlantException afterLogout = assertThrows(
                PlantException.class,
                () -> plantResolver.requireVerifier("Bearer " + verifierRes.token())
        );
        assertEquals(HttpStatus.UNAUTHORIZED, afterLogout.getStatus());
    }

    @Test
    void wrongPasswordAndSuspendedUserRejected() {
        TokenSessionStore store = new TokenSessionStore(emptyProvider());
        MongoTemplate mongo = mock(MongoTemplate.class);
        UserAccount suspended = new UserAccount();
        suspended.id = "U-0004";
        suspended.email = "farmer@t14.test";
        suspended.name = "ถูกระงับ";
        suspended.role = "Farmer";
        suspended.status = "suspended";
        when(mongo.findOne(any(Query.class), eq(UserAccount.class), eq("user_accounts"))).thenReturn(suspended);

        AuthService authService = newAuthService(store, mongo);

        ResponseStatusException wrongPass = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(new LoginRequest("verifier@t14.test", "wrong-pass", false))
        );
        assertEquals(HttpStatus.UNAUTHORIZED, wrongPass.getStatusCode());

        ResponseStatusException suspendedEx = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(new LoginRequest("farmer@t14.test", "FarmerT14!2026", false))
        );
        assertEquals(HttpStatus.UNAUTHORIZED, suspendedEx.getStatusCode());
    }
}
