package th.ac.ipm.auth.checklist;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.checklist.ChecklistData.Checklist;
import th.ac.ipm.auth.checklist.ChecklistData.ChecklistItem;
import th.ac.ipm.auth.checklist.ChecklistData.Template;
import th.ac.ipm.auth.checklist.ChecklistData.TemplateItem;
import th.ac.ipm.auth.checklist.ChecklistService.ItemInput;
import th.ac.ipm.auth.checklist.ChecklistService.TemplateInput;

class ChecklistDocumentsTest {
    private MongoTemplate mongo;
    private ChecklistFiles files;
    private ChecklistService service;

    @BeforeEach
    void setUp() {
        mongo = mock(MongoTemplate.class);
        files = mock(ChecklistFiles.class);
        service = new ChecklistService(mongo, files);
        when(mongo.insert(any(Checklist.class))).thenAnswer(call -> call.getArgument(0));
        when(mongo.save(any(Checklist.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    @DisplayName("TC-01 สร้างเช็กลิสต์จากสำเนาแม่แบบ")
    void createsChecklistFromTemplateSnapshot() {
        Template template = new Template();
        template.id = "template-1";
        template.name = "เอกสารคำขอ";
        template.version = 2;
        template.active = true;
        template.certificateType = "ขึ้นทะเบียน";
        TemplateItem row = new TemplateItem();
        row.id = "item-1";
        row.name = "เอกสารหลัก";
        row.required = true;
        row.fileRequired = true;
        row.acceptedTypes = new ArrayList<>(List.of("pdf"));
        row.maxFileSizeMb = 5;
        template.items.add(row);
        when(mongo.findById("template-1", Template.class)).thenReturn(template);

        Checklist result = service.create("เกษตรกร", new ChecklistService.ChecklistInput("template-1", "APP-1", null));
        row.name = "เปลี่ยนแม่แบบ";
        row.acceptedTypes.add("png");

        assertEquals(2, result.templateVersion);
        assertEquals("APP-1", result.applicationId);
        assertEquals("เอกสารหลัก", result.items.get(0).name);
        assertEquals(List.of("pdf"), result.items.get(0).acceptedTypes);
        assertEquals("in-progress", result.status);
        assertEquals(0, result.progressPercent);
    }

    @Test
    @DisplayName("TC-02 ติ๊กครบแล้วคำนวณความพร้อม")
    void calculatesReadinessWhenRequiredItemIsChecked() {
        Checklist list = checklist(false);
        when(mongo.findOne(any(Query.class), eq(Checklist.class))).thenReturn(list);

        Checklist result = service.check("เกษตรกร", "list-1", "item-1", true);

        assertTrue(result.items.get(0).checked);
        assertEquals(100, result.progressPercent);
        assertEquals("ready", result.status);
    }

    @Test
    @DisplayName("TC-03 ติ๊กเอกสารที่ต้องแนบไฟล์โดยยังไม่มีไฟล์")
    void rejectsCheckWithoutRequiredFile() {
        when(mongo.findOne(any(Query.class), eq(Checklist.class))).thenReturn(checklist(true));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.check("เกษตรกร", "list-1", "item-1", true));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(mongo, never()).save(any(Checklist.class));
    }

    @Test
    @DisplayName("TC-04 เปลี่ยนไฟล์แนบและปรับสถานะรายการ")
    void replacesFileAndUpdatesProgress() {
        Checklist list = checklist(true);
        list.items.get(0).fileId = "old-file";
        when(mongo.findOne(any(Query.class), eq(Checklist.class))).thenReturn(list);
        MockMultipartFile file = new MockMultipartFile("file", "document.pdf", "application/pdf", new byte[] {1, 2, 3});
        when(files.store(same(file), anyList(), eq(5))).thenReturn("new-file");

        Checklist result = service.upload("เกษตรกร", "list-1", "item-1", file);

        assertEquals("new-file", result.items.get(0).fileId);
        assertEquals("document.pdf", result.items.get(0).originalFileName);
        assertTrue(result.items.get(0).checked);
        assertEquals("ready", result.status);
        verify(files).delete("old-file");
    }

    @Test
    @DisplayName("TC-05 ลบไฟล์บังคับแล้วปรับความพร้อม")
    void removingRequiredFileResetsReadiness() {
        Checklist list = checklist(true);
        list.items.get(0).fileId = "file-1";
        list.items.get(0).checked = true;
        when(mongo.findOne(any(Query.class), eq(Checklist.class))).thenReturn(list);

        Checklist result = service.removeFile("เกษตรกร", "list-1", "item-1");

        assertNull(result.items.get(0).fileId);
        assertFalse(result.items.get(0).checked);
        assertEquals(0, result.progressPercent);
        assertEquals("in-progress", result.status);
        verify(files).delete("file-1");
    }

    @Test
    @DisplayName("TC-06 ไม่สร้างเช็กลิสต์เมื่อแม่แบบไม่เปิดใช้งาน")
    void rejectsInactiveTemplate() {
        Template template = new Template();
        template.id = "template-1";
        template.active = false;
        when(mongo.findById("template-1", Template.class)).thenReturn(template);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.create("เกษตรกร", new ChecklistService.ChecklistInput("template-1", "APP-1", null)));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(mongo, never()).insert(any(Checklist.class));
    }

    @Test
    @DisplayName("TC-07 แจ้งเมื่อไม่พบแม่แบบ")
    void reportsMissingTemplate() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.create("เกษตรกร", new ChecklistService.ChecklistInput("missing", "APP-1", null)));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(mongo, never()).insert(any(Checklist.class));
    }

    @Test
    @DisplayName("TC-08 ไม่สร้างแม่แบบเมื่อชื่อรายการซ้ำ")
    void rejectsDuplicateTemplateItemNames() {
        ItemInput first = new ItemInput(null, "เอกสารหลัก", "", true, false, List.of(), 5);
        ItemInput second = new ItemInput(null, " เอกสารหลัก ", "", false, false, List.of(), 5);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.createTemplate(new TemplateInput(null, "แม่แบบ", "ขึ้นทะเบียน", List.of(first, second)), "ผู้ดูแล"));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(mongo, never()).insert(any(Template.class));
    }

    @Test
    @DisplayName("TC-09 ไม่สร้างแม่แบบเมื่อขนาดไฟล์เกินกำหนด")
    void rejectsOversizedTemplateLimit() {
        ItemInput row = new ItemInput(null, "เอกสารหลัก", "", true, true, List.of("pdf"), 21);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.createTemplate(new TemplateInput(null, "แม่แบบ", "ขึ้นทะเบียน", List.of(row)), "ผู้ดูแล"));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(mongo, never()).insert(any(Template.class));
    }

    @Test
    @DisplayName("TC-10 ยกเลิกการติ๊กแล้วปรับความพร้อม")
    void resetsReadinessWhenUnchecked() {
        Checklist list = checklist(false);
        list.items.get(0).checked = true;
        when(mongo.findOne(any(Query.class), eq(Checklist.class))).thenReturn(list);

        Checklist result = service.check("เกษตรกร", "list-1", "item-1", false);

        assertFalse(result.items.get(0).checked);
        assertEquals(0, result.progressPercent);
        assertEquals("in-progress", result.status);
    }

    private static Checklist checklist(boolean fileRequired) {
        Checklist list = new Checklist();
        list.id = "list-1";
        list.user = "เกษตรกร";
        ChecklistItem item = new ChecklistItem();
        item.id = "item-1";
        item.name = "เอกสารหลัก";
        item.required = true;
        item.fileRequired = fileRequired;
        item.acceptedTypes = new ArrayList<>(List.of("pdf"));
        item.maxFileSizeMb = 5;
        list.items.add(item);
        return list;
    }
}
