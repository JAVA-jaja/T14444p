package th.ac.ipm.inspection;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;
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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import th.ac.ipm.auth.PlantRightsApplication;
import th.ac.ipm.inspection.model.DocumentRejectTypeEntity;
import th.ac.ipm.inspection.repository.DocumentRejectTypeRepository;

@SpringBootTest(classes = PlantRightsApplication.class)
@AutoConfigureMockMvc
class InspectionUseCasesIntegrationTest {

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
    private MongoTemplate mongoTemplate;

    @Autowired
    private DocumentRejectTypeRepository rejectTypeRepository;

    @BeforeEach
    void resetDatabase() {
        mongoTemplate.dropCollection("applications");
        mongoTemplate.dropCollection("counters");
        mongoTemplate.dropCollection("task_assignments");
        mongoTemplate.dropCollection("inspection_records");
        mongoTemplate.dropCollection("approval_decisions");
        mongoTemplate.dropCollection("document_reject_types");

        rejectTypeRepository.saveAll(List.of(
                new DocumentRejectTypeEntity(1, "DOC_INCOMPLETE", "เอกสารไม่ครบถ้วน / ขาดหน้าสำคัญ", "ความครบถ้วน", true),
                new DocumentRejectTypeEntity(2, "DOC_BLURRY", "ไฟล์ไม่ชัดเจน / ภาพเบลอ / อ่านข้อความไม่ได้", "คุณภาพไฟล์", true)
        ));
    }

    private String submitPayload(boolean submitNow) {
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
                    "MorphologyTrait": "ต้นสูง 110 ซม.",
                    "PlantingLocation": "แปลงทดลอง จ.เพชรบูรณ์"
                  },
                  "Documents": [
                    {
                      "FileName": "plant_photo.jpg",
                      "FileUrl": "/api/applications/files/sample.jpg",
                      "FileType": "JPG"
                    }
                  ],
                  "submitNow": %s
                }
                """.formatted(submitNow);
    }

    @Test
    @DisplayName("Cross-System E2E: Submit -> Assign -> Start Review -> Reject Doc -> Need Revision -> Resubmit -> Approve")
    void endToEndCrossSystemInspectionFlow() throws Exception {
        // 1. Draft must NOT appear in inspection queue
        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(submitPayload(false)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/inspections/queue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 2. Submit new application from System 3
        MvcResult createRes = mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(submitPayload(true)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.CurrentStatus", is("SUBMITTED")))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createRes.getResponse().getContentAsString());
        int appId = createdJson.get("Application_Id").asInt();
        int docId = createdJson.get("Documents").get(0).get("Document_Id").asInt();

        // 3. Verify System 4 queue returns the submitted item
        mockMvc.perform(get("/api/inspections/queue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].Application_Id", is(appId)))
                .andExpect(jsonPath("$[0].CurrentStatus", is("SUBMITTED")));

        // 4. Assign officer (UC4.1)
        mockMvc.perform(post("/api/inspections/{id}/assign", appId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "AssignedOfficer_Id": 2001,
                                  "AssignedOfficerName": "นายสมชาย ตรวจดี",
                                  "PriorityLevel": "HIGH"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.AssignmentStatus", is("ASSIGNED")))
                .andExpect(jsonPath("$.PriorityLevel", is("HIGH")));

        // 5. Start review -> UNDER_REVIEW & ACCEPTED
        mockMvc.perform(post("/api/inspections/{id}/start-review", appId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application.CurrentStatus", is("UNDER_REVIEW")))
                .andExpect(jsonPath("$.assignment.AssignmentStatus", is("ACCEPTED")));

        // 6. Verify document as REJECTED with RejectionType_Id = 2 (UC4.2)
        mockMvc.perform(put("/api/inspections/{id}/documents/{docId}", appId, docId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "VerifyStatus": "REJECTED",
                                  "RejectionType_Id": 2,
                                  "OfficerRemark": "ภาพถ่ายเมล็ดไม่ชัด กรุณาอัปโหลดใหม่"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.VerifyStatus", is("REJECTED")))
                .andExpect(jsonPath("$.RejectionType_Id", is(2)))
                .andExpect(jsonPath("$.OfficerRemark", is("ภาพถ่ายเมล็ดไม่ชัด กรุณาอัปโหลดใหม่")));

        // 7. Send back for revision -> NEED_REVISION (UC4.3)
        mockMvc.perform(post("/api/inspections/{id}/decision", appId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "action": "NEED_REVISION",
                                  "isDocumentComplete": false,
                                  "isQualificationPassed": true,
                                  "additionalDocRequest": "ภาพถ่ายเมล็ดคมชัด",
                                  "remark": "กรุณาอัปโหลดภาพถ่ายเมล็ดใหม่"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application.CurrentStatus", is("NEED_REVISION")))
                .andExpect(jsonPath("$.inspectionRecord.InspectionResult", is("NEED_REVISION")));

        // 8. Applicant edits & resubmits in System 3 -> RESUBMITTED (UC3.5)
        mockMvc.perform(put("/api/applications/{id}", appId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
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
                                    "MorphologyTrait": "ต้นสูง 110 ซม.",
                                    "PlantingLocation": "แปลงทดลอง จ.เพชรบูรณ์"
                                  },
                                  "Documents": [
                                    {
                                      "FileName": "plant_photo_hd.jpg",
                                      "FileUrl": "/api/applications/files/sample-hd.jpg",
                                      "FileType": "JPG"
                                    }
                                  ],
                                  "submitNow": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.CurrentStatus", is("RESUBMITTED")));

        // 9. Officer approves application (UC4.4)
        mockMvc.perform(post("/api/inspections/{id}/decision", appId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "action": "APPROVED",
                                  "isDocumentComplete": true,
                                  "isQualificationPassed": true,
                                  "remark": "เอกสารและคุณสมบัติครบถ้วน อนุมัติขึ้นทะเบียน"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application.CurrentStatus", is("APPROVED")))
                .andExpect(jsonPath("$.application.ApprovedAt", notNullValue()))
                .andExpect(jsonPath("$.approvalDecision.Decision", is("APPROVED")))
                .andExpect(jsonPath("$.assignment.AssignmentStatus", is("COMPLETED")));
    }

    @Test
    @DisplayName("Validation & Reject Guard: Missing remarks blocked, REJECTED prevents duplicate decisions")
    void validationAndRejectFlow() throws Exception {
        MvcResult createRes = mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(submitPayload(true)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode created = objectMapper.readTree(createRes.getResponse().getContentAsString());
        int appId = created.get("Application_Id").asInt();
        int docId = created.get("Documents").get(0).get("Document_Id").asInt();

        // Reject document without OfficerRemark -> 400
        mockMvc.perform(put("/api/inspections/{id}/documents/{docId}", appId, docId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "VerifyStatus": "REJECTED",
                                  "RejectionType_Id": 1,
                                  "OfficerRemark": ""
                                }
                                """))
                .andExpect(status().isBadRequest());

        // NEED_REVISION without remark -> 400
        mockMvc.perform(post("/api/inspections/{id}/decision", appId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "action": "NEED_REVISION",
                                  "remark": ""
                                }
                                """))
                .andExpect(status().isBadRequest());

        // REJECTED with remark -> 200
        mockMvc.perform(post("/api/inspections/{id}/decision", appId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "action": "REJECTED",
                                  "isDocumentComplete": false,
                                  "isQualificationPassed": false,
                                  "remark": "คุณสมบัติไม่ผ่านเกณฑ์"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application.CurrentStatus", is("REJECTED")))
                .andExpect(jsonPath("$.approvalDecision.Decision", is("REJECTED")));

        // Second decision after REJECTED -> 400
        mockMvc.perform(post("/api/inspections/{id}/decision", appId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "action": "APPROVED",
                                  "remark": "ลองอนุมัติซ้ำ"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
}
