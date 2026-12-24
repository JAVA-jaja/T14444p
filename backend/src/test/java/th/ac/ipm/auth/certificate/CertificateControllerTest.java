package th.ac.ipm.auth.certificate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import th.ac.ipm.auth.certificate.controller.CertificateController;
import th.ac.ipm.auth.certificate.controller.FileDownloadController;
import th.ac.ipm.auth.certificate.dto.CertificateAdminPageResponse;
import th.ac.ipm.auth.certificate.dto.CertificateKpiDto;
import th.ac.ipm.auth.certificate.dto.CertificatePageResponse;
import th.ac.ipm.auth.certificate.dto.PublicCertificateDto;
import th.ac.ipm.auth.certificate.exception.CertException;
import th.ac.ipm.auth.certificate.exception.CertExceptionHandler;
import th.ac.ipm.auth.certificate.model.CertificateStatus;
import th.ac.ipm.auth.certificate.security.CertAuthResolver;
import th.ac.ipm.auth.certificate.security.CertUserPrincipal;
import th.ac.ipm.auth.certificate.security.DefaultCertAuthResolver;
import th.ac.ipm.auth.certificate.security.VerifyRateLimiter;
import th.ac.ipm.auth.certificate.service.CertificateService;
import th.ac.ipm.auth.certificate.service.PrivateFileStorageService;
import th.ac.ipm.auth.service.TokenSessionStore;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({CertificateController.class, FileDownloadController.class})
@AutoConfigureMockMvc(addFilters = false)
@Import(CertExceptionHandler.class)
@ActiveProfiles("web-test")
class CertificateControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CertificateService certificateService;

    @MockitoBean
    private PrivateFileStorageService fileStorageService;

    @MockitoBean
    private CertAuthResolver authResolver;

    @MockitoBean
    private VerifyRateLimiter verifyRateLimiter;

    @Test
    void verifyPublic_noLoginRequired_returnsPublicFields() throws Exception {
        PublicCertificateDto dto = new PublicCertificateDto(
                "CERT-2569-00124", "นายสมชาย ใจดี", "ข้าวหอมมะลิ 105",
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 1), LocalDate.of(2027, 10, 1),
                CertificateStatus.ACTIVE, "ใช้งานได้ปกติ"
        );
        when(certificateService.verifyPublic("CERT-2569-00124")).thenReturn(dto);

        mockMvc.perform(get("/api/v1/certificates/verify/CERT-2569-00124"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.certificateNumber").value("CERT-2569-00124"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.farmerId").doesNotExist());
    }

    @Test
    void verifyPublic_invalidNumber_returns404() throws Exception {
        when(certificateService.verifyPublic("CERT-9999-99999"))
                .thenThrow(new CertException(HttpStatus.NOT_FOUND, "ไม่พบข้อมูลใบรับรองนี้"));

        mockMvc.perform(get("/api/v1/certificates/verify/CERT-9999-99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("ไม่พบข้อมูลใบรับรองนี้"));
    }

    @Test
    void myCertificates_missingToken_returns401() throws Exception {
        when(authResolver.requireFarmer(null))
                .thenThrow(new CertException(HttpStatus.UNAUTHORIZED, "กรุณาเข้าสู่ระบบ"));

        mockMvc.perform(get("/api/v1/certificates/my"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void adminCertificates_farmerRole_returns403() throws Exception {
        when(authResolver.requireVerifier("Bearer farmer-tok"))
                .thenThrow(new CertException(HttpStatus.FORBIDDEN, "ไม่มีสิทธิ์ดำเนินการนี้"));

        mockMvc.perform(get("/api/v1/certificates/admin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer farmer-tok"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void myCertificates_farmerToken_succeeds() throws Exception {
        CertUserPrincipal farmer = new CertUserPrincipal("FARMER-001", "นายสมชาย ใจดี", "Farmer");
        when(authResolver.requireFarmer("Bearer farmer-tok")).thenReturn(farmer);
        when(certificateService.getMyCertificates(eq("FARMER-001"), any(), anyInt(), anyInt()))
                .thenReturn(new CertificatePageResponse(List.of(), 1, 20, 0));

        mockMvc.perform(get("/api/v1/certificates/my")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer farmer-tok"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void downloadPdf_authorized_returnsAttachmentPdf() throws Exception {
        CertUserPrincipal farmer = new CertUserPrincipal("FARMER-001", "นายสมชาย ใจดี", "Farmer");
        when(authResolver.requireFarmerOrVerifier("Bearer farmer-tok")).thenReturn(farmer);
        when(certificateService.getCertificateNumberForDownload("c-1", farmer)).thenReturn("CERT-2569-00124");
        when(certificateService.generatePdf("c-1", farmer)).thenReturn("%PDF-1.4 mock".getBytes());

        mockMvc.perform(get("/api/v1/certificates/c-1/pdf")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer farmer-tok"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, org.hamcrest.Matchers.containsString("CERT-2569-00124.pdf")));
    }

    @Test
    void adminAndStatusAction_verifierToken_worksAndValidatesEvidence() throws Exception {
        CertUserPrincipal verifier = new CertUserPrincipal("VERIFIER-001", "วิภา ตรวจดี", "Verifier");
        when(authResolver.requireVerifier("Bearer verifier-tok")).thenReturn(verifier);
        when(certificateService.getAdminCertificates(any(), any(), anyInt(), anyInt()))
                .thenReturn(new CertificateAdminPageResponse(new CertificateKpiDto(6, 2, 1), List.of(), 1, 20, 0));

        mockMvc.perform(get("/api/v1/certificates/admin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer verifier-tok"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kpi.total").value(6));

        // Missing evidence part -> 400
        mockMvc.perform(multipart("/api/v1/certificates/c-1/status-action")
                        .param("action", "SUSPEND")
                        .param("reason", "เหตุผล")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer verifier-tok"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Present empty file -> service throws 400
        MockMultipartFile emptyEvidence = new MockMultipartFile("evidence", "empty.pdf", "application/pdf", new byte[0]);
        when(certificateService.applyStatusAction(eq("c-1"), eq("SUSPEND"), eq(""), any(), eq(verifier)))
                .thenThrow(new CertException(HttpStatus.BAD_REQUEST, "กรุณาระบุเหตุผลและแนบหลักฐานประกอบให้ครบถ้วน"));

        mockMvc.perform(multipart("/api/v1/certificates/c-1/status-action")
                        .file(emptyEvidence)
                        .param("action", "SUSPEND")
                        .param("reason", "")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer verifier-tok"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("กรุณาระบุเหตุผลและแนบหลักฐานประกอบให้ครบถ้วน"));
    }

    @Test
    void defaultCertAuthResolver_validatesSessionAndRole() {
        ObjectProvider<MongoTemplate> emptyProvider = org.mockito.Mockito.mock(ObjectProvider.class);
        TokenSessionStore store = new TokenSessionStore(emptyProvider);
        store.create("farmer-tok", "U-0003", "ประยูร ทำนาดี", "Farmer", false);
        store.create("verifier-tok", "U-0002", "วิภา ตรวจดี", "Verifier", false);

        DefaultCertAuthResolver resolver = new DefaultCertAuthResolver(store);
        CertException noAuth = assertThrows(CertException.class, () -> resolver.requireFarmer(null));
        assertEquals(HttpStatus.UNAUTHORIZED, noAuth.getStatus());

        CertException unknownTok = assertThrows(CertException.class, () -> resolver.requireVerifier("Bearer unknown-tok"));
        assertEquals(HttpStatus.UNAUTHORIZED, unknownTok.getStatus());

        CertException wrongRole = assertThrows(CertException.class, () -> resolver.requireVerifier("Bearer farmer-tok"));
        assertEquals(HttpStatus.FORBIDDEN, wrongRole.getStatus());

        CertUserPrincipal farmer = resolver.requireFarmer("Bearer farmer-tok");
        assertEquals("U-0003", farmer.userId());
        assertEquals("ประยูร ทำนาดี", farmer.name());

        CertUserPrincipal verifier = resolver.requireVerifier("Bearer verifier-tok");
        assertEquals("U-0002", verifier.userId());
    }
}
