package th.ac.ipm.auth.checklist;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.checklist.ChecklistData.Checklist;
import th.ac.ipm.auth.checklist.ChecklistData.ChecklistItem;
import th.ac.ipm.auth.checklist.ChecklistData.Template;
import th.ac.ipm.auth.checklist.ChecklistData.TemplateItem;
import th.ac.ipm.auth.checklist.ChecklistService.ChecklistInput;
import th.ac.ipm.auth.checklist.ChecklistService.ItemInput;
import th.ac.ipm.auth.checklist.ChecklistService.TemplateInput;
import th.ac.ipm.testsupport.TestResultTable;

class ChecklistDocumentsTest {
    @RegisterExtension static final TestResultTable results = new TestResultTable();
    private MongoTemplate mongo;
    private ChecklistFiles files;
    private ChecklistService service;

    @BeforeEach void setUp() {
        mongo = mock(MongoTemplate.class);
        files = mock(ChecklistFiles.class);
        service = new ChecklistService(mongo, files);
        when(mongo.insert(any(Checklist.class))).thenAnswer(call -> call.getArgument(0));
        when(mongo.save(any(Checklist.class))).thenAnswer(call -> call.getArgument(0));
        when(mongo.save(any(Template.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test @DisplayName("TC-01 ดูแม่แบบ")
    void listsTemplates() {
        Template template = template();
        when(mongo.find(any(Query.class), eq(Template.class))).thenReturn(List.of(template));
        assertEquals(List.of(template), service.templates(false));
    }

    @Test @DisplayName("TC-02 สร้างแม่แบบ")
    void createsTemplate() {
        AtomicReference<Template> inserted = new AtomicReference<>();
        when(mongo.insert(any(Template.class))).thenAnswer(call -> {
            Template value = call.getArgument(0); inserted.set(value); return value;
        });
        when(mongo.findById(anyString(), eq(Template.class))).thenAnswer(call -> inserted.get());
        ItemInput row = new ItemInput(null, "เอกสารหลัก", "", true, true, List.of("pdf"), 5);
        Template result = service.createTemplate(new TemplateInput(null, "แม่แบบ", "ขึ้นทะเบียน", List.of(row)), "admin");
        assertEquals(1, result.version);
        assertTrue(result.active);
        assertEquals("เอกสารหลัก", result.items.get(0).name);
    }

    @Test @DisplayName("TC-03 เปลี่ยนสถานะแม่แบบ")
    void deactivatesTemplate() {
        Template template = template();
        when(mongo.findById("template-1", Template.class)).thenReturn(template);
        assertFalse(service.setActive("template-1", false).active);
        verify(mongo).save(template);
    }

    @Test @DisplayName("TC-04 แนบไฟล์ตัวอย่าง")
    void attachesSampleFile() {
        Template template = template();
        when(mongo.findById("template-1", Template.class)).thenReturn(template);
        MockMultipartFile file = pdf();
        when(files.store(same(file), anyList(), eq(5))).thenReturn("sample-1");
        Template result = service.sample("template-1", "item-1", file);
        assertEquals("sample-1", result.items.get(0).sampleFileId);
        assertEquals("document.pdf", result.items.get(0).sampleFileName);
    }

    @Test @DisplayName("TC-05 ดูรายการเช็กลิสต์")
    void listsMyChecklists() {
        Checklist list = checklist();
        when(mongo.find(any(Query.class), eq(Checklist.class))).thenReturn(List.of(list));
        assertEquals(List.of(list), service.mine("เกษตรกร"));
    }

    @Test @DisplayName("TC-06 สร้างเช็กลิสต์")
    void createsChecklistFromTemplate() {
        Template template = template();
        when(mongo.findById("template-1", Template.class)).thenReturn(template);
        Checklist result = service.create("เกษตรกร", new ChecklistInput("template-1", "APP-1", null));
        assertEquals(2, result.templateVersion);
        assertEquals("APP-1", result.applicationId);
        assertEquals("เอกสารหลัก", result.items.get(0).name);
        assertEquals(0, result.progressPercent);
    }

    @Test @DisplayName("TC-07 ดูรายละเอียดเช็กลิสต์")
    void loadsChecklistDetails() {
        Checklist list = checklist();
        when(mongo.findOne(any(Query.class), eq(Checklist.class))).thenReturn(list);
        assertSame(list, service.get("เกษตรกร", "list-1"));
    }

    @Test @DisplayName("TC-08 ติ๊กเช็กลิสต์")
    void checksCompletedItem() {
        Checklist list = checklist();
        list.items.get(0).fileRequired = false;
        when(mongo.findOne(any(Query.class), eq(Checklist.class))).thenReturn(list);
        Checklist result = service.check("เกษตรกร", "list-1", "item-1", true);
        assertTrue(result.items.get(0).checked);
        assertEquals(100, result.progressPercent);
        assertEquals("ready", result.status);
    }

    @Test @DisplayName("TC-09 อัปโหลดไฟล์แนบ")
    void uploadsDocument() {
        Checklist list = checklist();
        when(mongo.findOne(any(Query.class), eq(Checklist.class))).thenReturn(list);
        MockMultipartFile file = pdf();
        when(files.store(same(file), anyList(), eq(5))).thenReturn("file-1");
        Checklist result = service.upload("เกษตรกร", "list-1", "item-1", file);
        assertEquals("file-1", result.items.get(0).fileId);
        assertEquals("ready", result.status);
    }

    @Test @DisplayName("TC-10 ลบไฟล์แนบ")
    void removesDocument() {
        Checklist list = checklist();
        list.items.get(0).fileId = "file-1";
        list.items.get(0).checked = true;
        when(mongo.findOne(any(Query.class), eq(Checklist.class))).thenReturn(list);
        Checklist result = service.removeFile("เกษตรกร", "list-1", "item-1");
        assertNull(result.items.get(0).fileId);
        assertEquals(0, result.progressPercent);
        verify(files).delete("file-1");
    }

    @Test @DisplayName("TC-11 ไม่มีแม่แบบ")
    void listsNoTemplates() {
        when(mongo.find(any(Query.class), eq(Template.class))).thenReturn(List.of());
        assertTrue(service.templates(false).isEmpty());
    }

    @Test @DisplayName("TC-12 ชื่อรายการในแม่แบบซ้ำ")
    void rejectsDuplicateTemplateItems() {
        ItemInput a = new ItemInput(null, "เอกสารหลัก", "", true, false, List.of(), 5);
        ItemInput b = new ItemInput(null, " เอกสารหลัก ", "", false, false, List.of(), 5);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.createTemplate(new TemplateInput(null, "แม่แบบ", "ขึ้นทะเบียน", List.of(a, b)), "admin"));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(mongo, never()).insert(any(Template.class));
    }

    @Test @DisplayName("TC-13 ขนาดไฟล์เกินกำหนด")
    void rejectsOversizedTemplateLimit() {
        ItemInput row = new ItemInput(null, "เอกสารหลัก", "", true, true, List.of("pdf"), 21);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.createTemplate(new TemplateInput(null, "แม่แบบ", "ขึ้นทะเบียน", List.of(row)), "admin"));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(mongo, never()).insert(any(Template.class));
    }

    @Test @DisplayName("TC-14 ไม่พบแม่แบบที่เปลี่ยนสถานะ")
    void reportsMissingTemplateOnStatusChange() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.setActive("missing", false));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(mongo, never()).save(any(Template.class));
    }

    @Test @DisplayName("TC-15 ไม่พบรายการสำหรับไฟล์ตัวอย่าง")
    void reportsMissingSampleItem() {
        when(mongo.findById("template-1", Template.class)).thenReturn(template());
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.sample("template-1", "missing", pdf()));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verifyNoInteractions(files);
    }

    @Test @DisplayName("TC-16 ไม่มีเช็กลิสต์")
    void listsNoChecklists() {
        when(mongo.find(any(Query.class), eq(Checklist.class))).thenReturn(List.of());
        assertTrue(service.mine("เกษตรกร").isEmpty());
    }

    @Test @DisplayName("TC-17 แม่แบบปิดใช้งาน")
    void rejectsInactiveTemplate() {
        Template value = template(); value.active = false;
        when(mongo.findById("template-1", Template.class)).thenReturn(value);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.create("เกษตรกร", new ChecklistInput("template-1", "APP-1", null)));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(mongo, never()).insert(any(Checklist.class));
    }

    @Test @DisplayName("TC-18 ไม่พบเช็กลิสต์")
    void reportsMissingChecklist() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.get("เกษตรกร", "missing"));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test @DisplayName("TC-19 ติ๊กก่อนแนบไฟล์บังคับ")
    void rejectsCheckWithoutRequiredFile() {
        when(mongo.findOne(any(Query.class), eq(Checklist.class))).thenReturn(checklist());
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.check("เกษตรกร", "list-1", "item-1", true));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(mongo, never()).save(any(Checklist.class));
    }

    @Test @DisplayName("TC-20 ยกเลิกการติ๊ก")
    void resetsReadinessWhenUnchecked() {
        Checklist list = checklist(); list.items.get(0).checked = true;
        when(mongo.findOne(any(Query.class), eq(Checklist.class))).thenReturn(list);
        Checklist result = service.check("เกษตรกร", "list-1", "item-1", false);
        assertFalse(result.items.get(0).checked);
        assertEquals(0, result.progressPercent);
        assertEquals("in-progress", result.status);
    }

    @Test @DisplayName("TC-21 เปลี่ยนไฟล์แนบ")
    void replacesDocument() {
        Checklist list = checklist(); list.items.get(0).fileId = "old-file";
        when(mongo.findOne(any(Query.class), eq(Checklist.class))).thenReturn(list);
        MockMultipartFile file = pdf();
        when(files.store(same(file), anyList(), eq(5))).thenReturn("new-file");
        Checklist result = service.upload("เกษตรกร", "list-1", "item-1", file);
        assertEquals("new-file", result.items.get(0).fileId);
        verify(files).delete("old-file");
    }

    @Test @DisplayName("TC-22 ลบไฟล์รายการที่ไม่บังคับ")
    void removesOptionalDocument() {
        Checklist list = checklist();
        list.items.get(0).fileRequired = false;
        list.items.get(0).fileId = "file-1"; list.items.get(0).checked = true;
        when(mongo.findOne(any(Query.class), eq(Checklist.class))).thenReturn(list);
        Checklist result = service.removeFile("เกษตรกร", "list-1", "item-1");
        assertNull(result.items.get(0).fileId);
        assertTrue(result.items.get(0).checked);
        verify(files).delete("file-1");
    }

    private static Template template() {
        Template template = new Template();
        template.id = "template-1"; template.rootId = "template-1";
        template.name = "เอกสารคำขอ"; template.version = 2; template.active = true;
        template.certificateType = "ขึ้นทะเบียน";
        TemplateItem item = new TemplateItem();
        item.id = "item-1"; item.name = "เอกสารหลัก"; item.required = true;
        item.fileRequired = true; item.acceptedTypes = List.of("pdf"); item.maxFileSizeMb = 5;
        template.items.add(item);
        return template;
    }

    private static Checklist checklist() {
        Checklist list = new Checklist(); list.id = "list-1"; list.user = "เกษตรกร";
        ChecklistItem item = new ChecklistItem(); item.id = "item-1"; item.name = "เอกสารหลัก";
        item.required = true; item.fileRequired = true; item.acceptedTypes = List.of("pdf"); item.maxFileSizeMb = 5;
        list.items.add(item); return list;
    }

    private static MockMultipartFile pdf() {
        return new MockMultipartFile("file", "document.pdf", "application/pdf", new byte[] {1, 2, 3});
    }
}
