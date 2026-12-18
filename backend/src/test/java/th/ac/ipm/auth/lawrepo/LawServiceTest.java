package th.ac.ipm.auth.lawrepo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.lawrepo.model.Law;
import th.ac.ipm.auth.lawrepo.model.LawSummary;
import th.ac.ipm.auth.lawrepo.model.LawVersion;
import th.ac.ipm.auth.lawrepo.model.Topic;
import th.ac.ipm.auth.lawrepo.store.EditTable;
import th.ac.ipm.auth.lawrepo.store.LawTable;
import th.ac.ipm.auth.lawrepo.store.SummaryTable;
import th.ac.ipm.auth.lawrepo.store.TopicTable;
import th.ac.ipm.auth.lawrepo.store.VerificationTable;
import th.ac.ipm.auth.lawrepo.service.LawRules;
import th.ac.ipm.auth.lawrepo.service.LawService;
import th.ac.ipm.auth.lawrepo.service.LawService.LawInput;
import th.ac.ipm.auth.lawrepo.service.LawService.VerificationInput;
import th.ac.ipm.auth.lawrepo.service.LawService.VersionInput;
import th.ac.ipm.auth.platform.PlantDirectory;
import th.ac.ipm.auth.platform.Sequences;

/** Law repository rules: validation messages, versions, links, verification. */
class LawServiceTest {
    LawTable laws = mock(LawTable.class);
    TopicTable topics = mock(TopicTable.class);
    SummaryTable summaries = mock(SummaryTable.class);
    VerificationTable verifications = mock(VerificationTable.class);
    EditTable edits = mock(EditTable.class);
    Sequences sequences = mock(Sequences.class);
    LawService service = new LawService(laws, topics, summaries, verifications, edits, PlantDirectory.demo(), sequences);
    Law l1;

    @BeforeEach void setUp() {
        AtomicInteger n = new AtomicInteger(100);
        when(sequences.next(anyString(), any())).thenAnswer(i -> n.incrementAndGet());
        l1 = new Law(); l1.id = "L1"; l1.name = "กฎหมายทดสอบ"; l1.type = LawRules.TYPES.get(0); l1.status = LawRules.STATUSES.get(0);
        LawVersion v = new LawVersion(); v.no = 1; v.publishedOn = "2026-01-01"; v.effectiveOn = "2026-01-02"; v.content = "เนื้อหา";
        l1.versions = new ArrayList<>(List.of(v));
        when(laws.findById("L1")).thenReturn(Optional.of(l1));
        when(laws.findById("L404")).thenReturn(Optional.empty());
        when(topics.findAll()).thenReturn(List.of(new Topic("T1", "การขึ้นทะเบียนพันธุ์")));
    }

    static HttpStatus status(Runnable r) {
        return (HttpStatus) assertThrows(ResponseStatusException.class, r::run).getStatusCode();
    }

    @Test void createLawValidatesAndStartsAtVersion1() {
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.createLaw(new LawInput(" ", "พระราชบัญญัติ", "ใช้บังคับ", "src", "", ""), "admin")));
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.createLaw(new LawInput("x", "ไม่มีประเภทนี้", "ใช้บังคับ", "src", "", ""), "admin")));
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.createLaw(new LawInput("x", "พระราชบัญญัติ", "ใช้บังคับ", "src", "ftp://x", ""), "admin")));
        var id = service.createLaw(new LawInput("ใหม่", "พระราชบัญญัติ", "ใช้บังคับ", "src", "", null), "admin").get("id");
        assertEquals("L101", id);
        verify(laws).save(argThat((Law l) -> l.versions.size() == 1 && l.versions.get(0).no == 1 && "".equals(l.sourceUrl) && "admin".equals(l.createdBy)));
        verify(laws).save(argThat((Law l) -> "".equals(l.versions.get(0).publishedOn) && "".equals(l.versions.get(0).effectiveOn))); // never today by default
        verify(edits).save(any(), any(), any());
    }

    @Test void newVersionLinksToPreviousAndChecksDates() {
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.createVersion("L1", new VersionInput("2026-05-01", "2026-04-01", "x", "note"), "a")));
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.createVersion("L1", new VersionInput("2026-05-01", "2026-05-01", "x", " "), "a")));
        assertEquals(2, service.createVersion("L1", new VersionInput("2026-05-01", "2026-06-01", "ใหม่", "เปลี่ยน"), "a").get("no"));
        assertEquals(1, l1.versions.get(1).previousNo);
        assertNotNull(l1.updatedAt, "an edit marks the law as updated");
        assertEquals(HttpStatus.NOT_FOUND, status(() -> service.saveVersionContent("L1", 9, new VersionInput("2026-05-01", "2026-05-01", "x", ""), "a")));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> service.createVersion("L404", new VersionInput("2026-05-01", "2026-05-01", "x", "n"), "a")));
    }

    @Test void summaryEditValidatesAndGoesBackToPending() {
        var sec = (java.util.function.BiFunction<String, String, LawSummary.Section>) LawSummary.Section::new;
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.saveSummary("L1", 1, new LawService.SummaryInput(List.of()), "a")));
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.saveSummary("L1", 1, new LawService.SummaryInput(List.of(sec.apply("หัวข้อ", " "))), "a")));
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.saveSummary("L1", 1, new LawService.SummaryInput(List.of(sec.apply("ก", "x"), sec.apply(" ก ", "y"))), "a")));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> service.saveSummary("L1", 9, new LawService.SummaryInput(List.of(sec.apply("ก", "x"))), "a")));
        service.saveSummary("L1", 1, new LawService.SummaryInput(List.of(sec.apply(" ใครต้องปฏิบัติ ", " เกษตรกร "))), "admin");
        verify(summaries).save(argThat((LawSummary s) -> "L1".equals(s.lawId) && s.versionNo == 1 && s.updatedAt != null
                && s.sections.equals(List.of(new LawSummary.Section("ใครต้องปฏิบัติ", "เกษตรกร")))), eq("admin"));
        verify(edits).save(argThat(e -> "แก้ไขสรุป".equals(e.type) && Integer.valueOf(1).equals(e.versionNo)), any(), any());
    }

    @Test void topicsAndPlantLinks() {
        assertEquals(HttpStatus.CONFLICT, status(() -> service.createTopic("การขึ้นทะเบียนพันธุ์")));
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.linkPlant("L1", "PLT-999999", LawRules.PLANT_RELATIONS.get(0), "a")));
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.linkPlant("L1", "PLT-000123", "?", "a")));
        service.linkPlant("L1", "plt-000123", LawRules.PLANT_RELATIONS.get(0), "a");
        assertEquals("PLT-000123", l1.plants.get(0).plantId);
        assertEquals(HttpStatus.CONFLICT, status(() -> service.linkPlant("L1", "PLT-000123", LawRules.PLANT_RELATIONS.get(1), "a")));
    }

    @Test void verificationRules() {
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.recordVerification(new VerificationInput("L1", "main", null, "fail", "สั้น"), "v")));
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.recordVerification(new VerificationInput("L1", "version", null, "pass", ""), "v")));
        assertEquals(HttpStatus.NOT_FOUND, status(() -> service.recordVerification(new VerificationInput("L1", "summary", 1, "pass", ""), "v")));
        LawSummary s = new LawSummary(); s.lawId = "L1"; s.versionNo = 1;
        when(summaries.findAll()).thenReturn(List.of(s));
        service.recordVerification(new VerificationInput("L1", "summary", 1, "pass", ""), "v");
        service.recordVerification(new VerificationInput("L1", "main", null, "fail", "วันที่ไม่ตรงต้นฉบับ"), "v");
        verify(verifications, times(2)).save(any());
    }
}
