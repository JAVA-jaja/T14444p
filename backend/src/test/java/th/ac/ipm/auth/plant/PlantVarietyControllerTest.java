package th.ac.ipm.auth.plant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import th.ac.ipm.auth.plant.controller.PlantVarietyController;
import th.ac.ipm.auth.plant.dto.PlantVarietyPageResponse;
import th.ac.ipm.auth.plant.exception.PlantException;
import th.ac.ipm.auth.plant.exception.PlantExceptionHandler;
import th.ac.ipm.auth.plant.model.FieldChange;
import th.ac.ipm.auth.plant.model.PlantStatus;
import th.ac.ipm.auth.plant.model.PlantVariety;
import th.ac.ipm.auth.plant.model.PlantVarietyHistory;
import th.ac.ipm.auth.plant.security.DefaultPlantAuthResolver;
import th.ac.ipm.auth.plant.security.PlantAuthResolver;
import th.ac.ipm.auth.plant.security.PlantOfficerPrincipal;
import th.ac.ipm.auth.plant.service.PlantVarietyService;
import th.ac.ipm.auth.service.TokenSessionStore;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PlantVarietyController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(PlantExceptionHandler.class)
@ActiveProfiles("web-test")
class PlantVarietyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PlantVarietyService plantService;

    @MockitoBean
    private PlantAuthResolver authResolver;

    @Test
    void listVarieties_publicAllowed() throws Exception {
        PlantVariety pv = new PlantVariety();
        pv.setId("pv-001");
        pv.setCode("PV-001");
        pv.setName("ข้าวหอมมะลิ 105");
        pv.setPlantType("ข้าว");
        pv.setTraits("หอม");
        pv.setStatus(PlantStatus.NATIVE);

        when(plantService.search(any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new PlantVarietyPageResponse(List.of(pv), 1, 20, 1));

        mockMvc.perform(get("/api/v1/plant-varieties"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].code").value("PV-001"))
                .andExpect(jsonPath("$.items[0].name").value("ข้าวหอมมะลิ 105"));
    }

    @Test
    void getVariety_notFound_returns404WithSpecErrorShape() throws Exception {
        when(plantService.findById("unknown"))
                .thenThrow(new PlantException(HttpStatus.NOT_FOUND, "ไม่พบข้อมูลพันธุ์พืช"));

        mockMvc.perform(get("/api/v1/plant-varieties/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("ไม่พบข้อมูลพันธุ์พืช"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void createVariety_missingToken_returns401() throws Exception {
        when(authResolver.requireVerifier(null))
                .thenThrow(new PlantException(HttpStatus.UNAUTHORIZED, "กรุณาเข้าสู่ระบบ"));

        MockMultipartFile dataPart = new MockMultipartFile(
                "data", "", "text/plain",
                "{\"code\":\"PV-010\",\"name\":\"พืชทดสอบ\",\"plantType\":\"ข้าว\",\"traits\":\"ทนแล้ง\",\"status\":\"NATIVE\"}".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/v1/plant-varieties").file(dataPart))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void createVariety_nonVerifierToken_returns403() throws Exception {
        when(authResolver.requireVerifier("Bearer farmer-token"))
                .thenThrow(new PlantException(HttpStatus.FORBIDDEN, "ไม่มีสิทธิ์ดำเนินการนี้"));

        MockMultipartFile dataPart = new MockMultipartFile(
                "data", "", "text/plain",
                "{\"code\":\"PV-010\",\"name\":\"พืชทดสอบ\",\"plantType\":\"ข้าว\",\"traits\":\"ทนแล้ง\",\"status\":\"NATIVE\"}".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/v1/plant-varieties")
                        .file(dataPart)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer farmer-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void createVariety_missingRequiredFields_returns400() throws Exception {
        when(authResolver.requireVerifier("Bearer verifier-token"))
                .thenReturn(new PlantOfficerPrincipal("VERIFIER-001", "วิภา ตรวจดี", "Verifier"));

        MockMultipartFile dataPart = new MockMultipartFile(
                "data", "", "text/plain",
                "{\"code\":\"PV-010\"}".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/v1/plant-varieties")
                        .file(dataPart)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer verifier-token"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("กรุณากรอกข้อมูลสำคัญให้ครบถ้วน"))
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void createAndHistory_verifierToken_succeeds() throws Exception {
        PlantOfficerPrincipal verifier = new PlantOfficerPrincipal("VERIFIER-001", "วิภา ตรวจดี", "Verifier");
        when(authResolver.requireVerifier("Bearer verifier-token")).thenReturn(verifier);

        PlantVariety created = new PlantVariety();
        created.setId("new-id");
        created.setCode("PV-006");
        created.setName("พืชทดสอบ");
        created.setPlantType("ข้าว");
        created.setTraits("ทนแล้ง");
        created.setStatus(PlantStatus.NATIVE);
        when(plantService.create(any(), any(), eq(verifier))).thenReturn(created);

        MockMultipartFile dataPart = new MockMultipartFile(
                "data", "", "text/plain",
                "{\"name\":\"พืชทดสอบ\",\"plantType\":\"ข้าว\",\"traits\":\"ทนแล้ง\",\"status\":\"NATIVE\"}".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/v1/plant-varieties")
                        .file(dataPart)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer verifier-token"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("new-id"))
                .andExpect(jsonPath("$.code").value("PV-006"));

        PlantVarietyHistory h = new PlantVarietyHistory();
        h.setId("h-1");
        h.setVarietyId("new-id");
        h.setOfficerName("วิภา ตรวจดี");
        h.setAction("CREATE");
        h.setChangedData(Map.of("name", new FieldChange(null, "พืชทดสอบ")));
        h.setUpdatedAt(Instant.now());
        when(plantService.getHistories("new-id")).thenReturn(List.of(h));

        mockMvc.perform(get("/api/v1/plant-varieties/new-id/histories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer verifier-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action").value("CREATE"))
                .andExpect(jsonPath("$[0].changedData.name.new").value("พืชทดสอบ"));
    }

    @Test
    void updateVariety_verifierToken_succeeds() throws Exception {
        PlantOfficerPrincipal verifier = new PlantOfficerPrincipal("VERIFIER-001", "วิภา ตรวจดี", "Verifier");
        when(authResolver.requireVerifier("Bearer verifier-token")).thenReturn(verifier);

        PlantVariety updated = new PlantVariety();
        updated.setId("pv-001");
        updated.setCode("PV-001");
        updated.setName("ข้าวหอมมะลิ 105 ปรับปรุง");
        updated.setPlantType("ข้าว");
        updated.setTraits("หอม");
        updated.setStatus(PlantStatus.CONTROLLED);
        updated.setVersion(3L);
        when(plantService.update(eq("pv-001"), any(), any(), eq(verifier))).thenReturn(updated);

        mockMvc.perform(multipart("/api/v1/plant-varieties/pv-001")
                        .param("data", "{\"code\":\"PV-001\",\"name\":\"ข้าวหอมมะลิ 105 ปรับปรุง\",\"plantType\":\"ข้าว\",\"traits\":\"หอม\",\"status\":\"CONTROLLED\",\"version\":2}")
                        .with(req -> {
                            req.setMethod("PUT");
                            return req;
                        })
                        .header(HttpHeaders.AUTHORIZATION, "Bearer verifier-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONTROLLED"))
                .andExpect(jsonPath("$.version").value(3));
    }

    @Test
    void defaultAuthResolver_validatesSessionAndRole() {
        ObjectProvider<MongoTemplate> emptyProvider = org.mockito.Mockito.mock(ObjectProvider.class);
        TokenSessionStore store = new TokenSessionStore(emptyProvider);
        store.create("verifier-tok", "U-0002", "วิภา ตรวจดี", "Verifier", false);
        store.create("farmer-tok", "U-0003", "ประยูร ทำนาดี", "Farmer", false);

        DefaultPlantAuthResolver resolver = new DefaultPlantAuthResolver(store);

        PlantException noHeader = assertThrows(PlantException.class, () -> resolver.requireVerifier(null));
        assertEquals(HttpStatus.UNAUTHORIZED, noHeader.getStatus());

        PlantException unknownToken = assertThrows(PlantException.class, () -> resolver.requireVerifier("Bearer unknown-token"));
        assertEquals(HttpStatus.UNAUTHORIZED, unknownToken.getStatus());

        PlantException farmerForbidden = assertThrows(PlantException.class, () -> resolver.requireVerifier("Bearer farmer-tok"));
        assertEquals(HttpStatus.FORBIDDEN, farmerForbidden.getStatus());

        PlantOfficerPrincipal principal = resolver.requireVerifier("Bearer verifier-tok");
        assertEquals("U-0002", principal.userId());
        assertEquals("วิภา ตรวจดี", principal.name());
        assertEquals("Verifier", principal.role());
    }
}
