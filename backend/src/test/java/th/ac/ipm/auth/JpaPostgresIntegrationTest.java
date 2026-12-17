package th.ac.ipm.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import th.ac.ipm.auth.certificate.model.CertificateStatus;
import th.ac.ipm.auth.certificate.security.CertUserPrincipal;
import th.ac.ipm.auth.certificate.security.DefaultCertAuthResolver;
import th.ac.ipm.auth.certificate.service.CertificateService;
import th.ac.ipm.auth.dto.LoginRequest;
import th.ac.ipm.auth.dto.LoginResponse;
import th.ac.ipm.auth.plant.dto.PlantVarietyRequest;
import th.ac.ipm.auth.plant.model.PlantStatus;
import th.ac.ipm.auth.plant.model.PlantVariety;
import th.ac.ipm.auth.plant.security.DefaultPlantAuthResolver;
import th.ac.ipm.auth.plant.security.PlantOfficerPrincipal;
import th.ac.ipm.auth.plant.service.PlantVarietyService;
import th.ac.ipm.auth.plantcheck.service.CheckService;
import th.ac.ipm.auth.plantcheck.service.RuleStore;
import th.ac.ipm.auth.platform.master.UserAccountRepository;
import th.ac.ipm.auth.service.AuthService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** End-to-end JPA schema, seeders, queries, and auth flow verification using H2 in PostgreSQL mode. */
@SpringBootTest
@ActiveProfiles("default")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:plant_rights_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class JpaPostgresIntegrationTest {

    @Autowired private UserAccountRepository userRepository;
    @Autowired private AuthService authService;
    @Autowired private DefaultPlantAuthResolver plantAuthResolver;
    @Autowired private PlantVarietyService plantVarietyService;
    @Autowired private CertificateService certificateService;
    @Autowired private DefaultCertAuthResolver certAuthResolver;
    @Autowired private RuleStore ruleStore;
    @Autowired private CheckService checkService;

    @Test
    void fullContextSeedsAndExecutesQueriesEndToEnd() {
        // Seeders populated users, plants, certificates, and plant-check rules
        assertEquals(5, userRepository.count());
        assertTrue(plantVarietyService.search(null, null, null, 1, 20).total() >= 5);
        assertFalse(ruleStore.findAll().isEmpty());

        // Login via AuthService creates server-side session
        LoginResponse verifierLogin = authService.login(new LoginRequest("verifier@t14.test", "VerifierT14!2026", false));
        PlantOfficerPrincipal officer = plantAuthResolver.requireVerifier("Bearer " + verifierLogin.token());
        assertEquals("U-0002", officer.userId());

        // Create and search PlantVariety via JPA Specification + PlantCodeGenerator
        PlantVarietyRequest createReq = new PlantVarietyRequest();
        createReq.setName("ข้าวเจ้าทดสอบ Postgres");
        createReq.setPlantType("ข้าว");
        createReq.setTraits("ทนแล้ง ผลผลิตสูง");
        createReq.setStatus(PlantStatus.NATIVE);
        PlantVariety created = plantVarietyService.create(createReq, null, officer);
        assertNotNull(created.getId());
        assertTrue(created.getCode().startsWith("PV-"));
        assertEquals(1, plantVarietyService.search("Postgres", PlantStatus.NATIVE, "ข้าว", 1, 10).total());
        assertEquals(1, plantVarietyService.getHistories(created.getId()).size());

        // Farmer certificates seeded for U-0003
        LoginResponse farmerLogin = authService.login(new LoginRequest("farmer@t14.test", "FarmerT14!2026", false));
        CertUserPrincipal farmer = certAuthResolver.requireFarmer("Bearer " + farmerLogin.token());
        var myCerts = certificateService.getMyCertificates(farmer.userId(), null, 1, 20);
        assertTrue(myCerts.total() >= 4);
        assertEquals(CertificateStatus.ACTIVE, certificateService.verifyPublic("CERT-2569-00124").status());

        // Plant-check evaluation
        var eval = checkService.evaluate(new CheckService.CheckInput("PLT-000123", "sell", null, null));
        assertNotNull(eval.get("overall"));
    }
}
