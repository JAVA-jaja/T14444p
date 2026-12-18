package th.ac.ipm.application;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import th.ac.ipm.auth.PlantRightsApplication;
import th.ac.ipm.application.model.ApplicantInfo;
import th.ac.ipm.application.model.ApplicationDocumentItem;
import th.ac.ipm.application.model.ApplicationEntity;
import th.ac.ipm.application.model.ApplicationStatusLog;
import th.ac.ipm.application.model.PlantVarietyDetail;
import th.ac.ipm.application.repository.ApplicationRepository;

@SpringBootTest(classes = PlantRightsApplication.class)
@AutoConfigureMockMvc
class ApplicationUseCasesIntegrationTest {

    @TempDir
    static Path tempUploadDir;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", () -> System.getenv().getOrDefault("TEST_MONGODB_URI", "mongodb://localhost:27017/plant_rights_test"));
        registry.add("app.upload.dir", () -> tempUploadDir.toAbsolutePath().toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ApplicationRepository repository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @BeforeEach
    void cleanDatabase() {
        mongoTemplate.dropCollection("applications");
        mongoTemplate.dropCollection("counters");
    }

    private String validSubmitPayload(boolean submitNow) {
        String docsJson = """
                [
                  {
                    "FileName": "id_card.pdf",
                    "FileUrl": "/api/applications/files/sample.pdf",
                    "FileType": "PDF"
                  }
                ]
                """;
        return """
                {
                  "ApplicationType": "NEW_VARIETY_REGISTRATION",
                  "Applicant_Id": 1001,
                  "Applicant": {
                    "Applicant_Id": 1001,
                    "FullName": "ประยูร ทำนาดี",
                    "Citizen_Id": "1450900123456",
                    "Phone": "081-234-5678",
                    "Address": "99 หมู่ 4 จ.เพชรบูรณ์"
                  },
                  "PlantVarietyDetail": {
                    "CropType": "ข้าว",
                    "VarietyNameTH": "ข้าวหอมทดสอบ 69",
                    "VarietyNameEN": "Hom Test 69",
                    "OriginHistory": "คัดเลือกสายพันธุ์บริสุทธิ์",
                    "MorphologyTrait": "ต้นสูง 110 ซม. เมล็ดเรียวยาว",
                    "PlantingLocation": "แปลงทดลอง จ.เพชรบูรณ์"
                  },
                  "Documents": %s,
                  "submitNow": %s
                }
                """.formatted(docsJson, submitNow);
    }

    @Test
    @DisplayName("UC3.1: บันทึกร่างคำขอ (DRAFT) ได้แม้ข้อมูลยังไม่ครบและไม่มีเอกสาร")
    void createDraft_allowsPartialData() throws Exception {
        String draftBody = """
                {
                  "ApplicationType": "VARIETY_CERTIFICATION",
                  "Applicant_Id": 1001,
                  "Applicant": { "FullName": "ประยูร ทำนาดี" },
                  "PlantVarietyDetail": { "CropType": "ทุเรียน", "VarietyNameTH": "ทุเรียนร่าง" },
                  "Documents": [],
                  "submitNow": false
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(draftBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.Application_Id", is(1)))
                .andExpect(jsonPath("$.ApplicationNo", containsString("APP-")))
                .andExpect(jsonPath("$.CurrentStatus", is("DRAFT")))
                .andExpect(jsonPath("$.StatusLogs", hasSize(1)))
                .andExpect(jsonPath("$.StatusLogs[0].ToStatus", is("DRAFT")));
    }

    @Test
    @DisplayName("UC3.2: ยื่นคำขอโดยไม่มีเอกสารแนบต้องไม่ผ่าน (400 Bad Request)")
    void submitWithoutDocuments_returnsBadRequest() throws Exception {
        String body = """
                {
                  "ApplicationType": "NEW_VARIETY_REGISTRATION",
                  "Applicant_Id": 1001,
                  "Applicant": {
                    "FullName": "ประยูร ทำนาดี",
                    "Citizen_Id": "1450900123456",
                    "Phone": "081-234-5678",
                    "Address": "99 หมู่ 4 จ.เพชรบูรณ์"
                  },
                  "PlantVarietyDetail": {
                    "CropType": "ข้าว",
                    "VarietyNameTH": "ข้าวหอมทดสอบ 69",
                    "OriginHistory": "คัดเลือกสายพันธุ์",
                    "MorphologyTrait": "ต้นสูง",
                    "PlantingLocation": "เพชรบูรณ์"
                  },
                  "Documents": [],
                  "submitNow": true
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("อย่างน้อย 1 ไฟล์")));
    }

    @Test
    @DisplayName("UC3.2: สร้างร่างแล้วแก้ไขข้อมูลและกดยื่นคำขอ (DRAFT -> SUBMITTED)")
    void createDraftThenUpdateAndSubmit_succeeds() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validSubmitPayload(false)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.CurrentStatus", is("DRAFT")))
                .andReturn();

        int appId = objectMapper.readTree(created.getResponse().getContentAsString()).get("Application_Id").asInt();

        mockMvc.perform(put("/api/applications/{id}", appId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validSubmitPayload(true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.CurrentStatus", is("SUBMITTED")))
                .andExpect(jsonPath("$.SubmittedAt").isNotEmpty())
                .andExpect(jsonPath("$.StatusLogs", hasSize(2)))
                .andExpect(jsonPath("$.StatusLogs[1].ToStatus", is("SUBMITTED")));

        // หลังจาก SUBMITTED แล้ว ต้องห้ามแก้ไข (409 Conflict)
        mockMvc.perform(put("/api/applications/{id}", appId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validSubmitPayload(false)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("UC3.3: แก้ไขคำขอที่ถูกตีกลับ (NEED_REVISION) อัปโหลดไฟล์ใหม่ทับไฟล์ไม่ผ่าน และส่งซ้ำ (RESUBMITTED)")
    void revisionFlow_replaceRejectedDocumentAndResubmit_succeeds() throws Exception {
        ApplicationEntity rev = new ApplicationEntity();
        rev.setApplicationId(99);
        rev.setApplicationNo("APP-2569-0099");
        rev.setApplicantId(1001);
        rev.setApplicant(new ApplicantInfo(1001, "ประยูร ทำนาดี", "1450900123456", "081-234-5678", "เพชรบูรณ์"));
        rev.setApplicationType("NEW_VARIETY_REGISTRATION");
        rev.setCurrentStatus("NEED_REVISION");
        rev.setCreatedAt(Instant.now());
        rev.setSubmittedAt(Instant.now());
        rev.setUpdatedAt(Instant.now());
        rev.setPlantVarietyDetail(new PlantVarietyDetail(
                99, 99, "ข้าว", "ข้าวแก้ไข", "Rice Fix", "ที่มา", "ลักษณะ", "เพชรบูรณ์"
        ));
        rev.setDocuments(List.of(
                new ApplicationDocumentItem(501, 99, "blur.jpg", "/api/applications/files/old.jpg", "JPG", "REJECTED", "ภาพไม่ชัด", Instant.now())
        ));
        rev.setStatusLogs(List.of(
                new ApplicationStatusLog(1, 99, "UNDER_REVIEW", "NEED_REVISION", 2001, "ภาพไม่ชัด", Instant.now())
        ));
        repository.save(rev);

        // ถ้าไม่เปลี่ยนไฟล์ที่ REJECTED แล้วกดส่งซ้ำ -> ต้องถูกปฏิเสธ 400
        String unchangedBody = """
                {
                  "ApplicationType": "NEW_VARIETY_REGISTRATION",
                  "Applicant_Id": 1001,
                  "Applicant": {
                    "Applicant_Id": 1001,
                    "FullName": "ประยูร ทำนาดี",
                    "Citizen_Id": "1450900123456",
                    "Phone": "081-234-5678",
                    "Address": "เพชรบูรณ์"
                  },
                  "PlantVarietyDetail": {
                    "CropType": "ข้าว",
                    "VarietyNameTH": "ข้าวแก้ไข",
                    "OriginHistory": "ที่มา",
                    "MorphologyTrait": "ลักษณะ",
                    "PlantingLocation": "เพชรบูรณ์"
                  },
                  "Documents": [
                    {
                      "Document_Id": 501,
                      "FileName": "blur.jpg",
                      "FileUrl": "/api/applications/files/old.jpg",
                      "FileType": "JPG",
                      "VerifyStatus": "REJECTED"
                    }
                  ],
                  "submitNow": true
                }
                """;
        mockMvc.perform(put("/api/applications/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unchangedBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("ยังมีเอกสารที่ไม่ผ่าน")));

        // เปลี่ยนไฟล์ใหม่ -> VerifyStatus ต้องถูกรีเซ็ตเป็น PENDING และสถานะคำขอเป็น RESUBMITTED
        String fixedBody = """
                {
                  "ApplicationType": "NEW_VARIETY_REGISTRATION",
                  "Applicant_Id": 1001,
                  "Applicant": {
                    "Applicant_Id": 1001,
                    "FullName": "ประยูร ทำนาดี",
                    "Citizen_Id": "1450900123456",
                    "Phone": "081-234-5678",
                    "Address": "เพชรบูรณ์"
                  },
                  "PlantVarietyDetail": {
                    "CropType": "ข้าว",
                    "VarietyNameTH": "ข้าวแก้ไข",
                    "OriginHistory": "ที่มา",
                    "MorphologyTrait": "ลักษณะ",
                    "PlantingLocation": "เพชรบูรณ์"
                  },
                  "Documents": [
                    {
                      "Document_Id": 501,
                      "FileName": "clear_new.jpg",
                      "FileUrl": "/api/applications/files/new.jpg",
                      "FileType": "JPG"
                    }
                  ],
                  "submitNow": true
                }
                """;
        mockMvc.perform(put("/api/applications/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fixedBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.CurrentStatus", is("RESUBMITTED")))
                .andExpect(jsonPath("$.Documents[0].VerifyStatus", is("PENDING")))
                .andExpect(jsonPath("$.Documents[0].OfficerRemark", is("")));
    }

    @Test
    @DisplayName("UC3.4: ยกเลิกคำขอ (CANCELLED) พร้อมบันทึก CancelReason และ CancelledAt")
    void cancelApplication_savesReasonAndTimestamp() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validSubmitPayload(true)))
                .andExpect(status().isCreated())
                .andReturn();

        int appId = objectMapper.readTree(created.getResponse().getContentAsString()).get("Application_Id").asInt();

        // ยกเลิกโดยไม่ระบุเหตุผล -> 400
        mockMvc.perform(post("/api/applications/{id}/cancel", appId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"\"}"))
                .andExpect(status().isBadRequest());

        // ยกเลิกพร้อมเหตุผล -> 200 CANCELLED
        mockMvc.perform(post("/api/applications/{id}/cancel", appId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"กรอกข้อมูลผิดพลาด\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.CurrentStatus", is("CANCELLED")))
                .andExpect(jsonPath("$.CancelReason", is("กรอกข้อมูลผิดพลาด")))
                .andExpect(jsonPath("$.CancelledAt").isNotEmpty());

        // ยกเลิกซ้ำ -> 409 Conflict
        mockMvc.perform(post("/api/applications/{id}/cancel", appId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"ลองซ้ำ\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("ค้นหา/กรองรายการคำขอ และตรวจสอบกรณีไม่พบ ID (404)")
    void listFilterAndNotFound() throws Exception {
        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validSubmitPayload(true)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/applications").param("q", "ข้าวหอมทดสอบ").param("status", "SUBMITTED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].PlantVarietyDetail.CropType", is("ข้าว")));

        mockMvc.perform(get("/api/applications/99999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/applications/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("รูปแบบพารามิเตอร์ไม่ถูกต้อง")));

        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("รูปแบบข้อมูล JSON ไม่ถูกต้อง")));
    }

    @Test
    @DisplayName("อัปโหลดและเปิดดูไฟล์เอกสารจริง (รองรับ PDF/JPG/PNG และบล็อกนามสกุลอันตราย)")
    void fileUploadAndDownload_worksAndRejectsDisallowedExtension() throws Exception {
        byte[] pdfBytes = "%PDF-1.4 mock content".getBytes();
        MockMultipartFile pdfFile = new MockMultipartFile("file", "test_doc.pdf", "application/pdf", pdfBytes);

        MvcResult uploadRes = mockMvc.perform(multipart("/api/applications/files").file(pdfFile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.FileName", is("test_doc.pdf")))
                .andExpect(jsonPath("$.FileType", is("PDF")))
                .andReturn();

        JsonNode node = objectMapper.readTree(uploadRes.getResponse().getContentAsString());
        String fileUrl = node.get("FileUrl").asText();

        mockMvc.perform(get(fileUrl))
                .andExpect(status().isOk())
                .andExpect(content().bytes(pdfBytes));

        MockMultipartFile badFile = new MockMultipartFile("file", "virus.exe", "application/octet-stream", new byte[]{1, 2, 3});
        mockMvc.perform(multipart("/api/applications/files").file(badFile))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("ชนิดไฟล์ไม่รองรับ")));
    }
}
