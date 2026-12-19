package th.ac.ipm.auth.plantcheck;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.plantcheck.model.Requirement;
import th.ac.ipm.auth.plantcheck.model.RequiredDocument;
import th.ac.ipm.auth.plantcheck.service.AdminService;
import th.ac.ipm.auth.plantcheck.service.RequirementRules;
import th.ac.ipm.auth.plantcheck.service.RuleStore;
import th.ac.ipm.auth.platform.PlantDirectory;
import th.ac.ipm.auth.platform.Sequences;

/** RuleVersion.status: DRAFT → REVIEWED → PUBLISHED (data dictionary). */
class ReviewFlowTest {
    RuleStore rules = mock(RuleStore.class);
    AdminService service = new AdminService(rules, PlantDirectory.demo(), new ObjectMapper(), mock(Sequences.class), mock(th.ac.ipm.auth.plantcheck.service.LawReader.class));
    Requirement r;
    Sequences mockSequences = mock(Sequences.class);
    AdminService serviceWithSeq = new AdminService(rules, PlantDirectory.demo(), new ObjectMapper(), mockSequences, mock(th.ac.ipm.auth.plantcheck.service.LawReader.class));

    @BeforeEach void setUp() {
        r = RequirementRulesTest.req(RequirementRulesTest.v(1, "published", RequirementRulesTest.days(-30)), RequirementRulesTest.v(2, "draft", RequirementRulesTest.days(30)));
        when(rules.findById("R1")).thenReturn(Optional.of(r));
        when(rules.save(any())).thenAnswer(i -> i.getArgument(0));
    }
    HttpStatus status(Runnable x) { return (HttpStatus) assertThrows(ResponseStatusException.class, x::run).getStatusCode(); }
    String draftStatus() { return r.versions.get(1).status; }

    @Test void publishNeedsReviewAndAnEditSendsTheDraftBack() {
        assertEquals(HttpStatus.CONFLICT, status(() -> service.publish("R1", "admin")), "a draft that was not reviewed cannot be published");
        service.review("R1");
        assertEquals("reviewed", draftStatus());
        assertEquals("reviewed", RequirementRules.versionState(r, r.versions.get(1)));
        assertEquals(HttpStatus.CONFLICT, status(() -> service.review("R1")));

        service.updateDocuments("R1", List.of(new RequiredDocument("เอกสารใหม่", "")));
        assertEquals("draft", draftStatus(), "editing a reviewed draft sends it back to draft");
        assertEquals(HttpStatus.CONFLICT, status(() -> service.publish("R1", "admin")));

        service.review("R1");
        service.publish("R1", "admin");
        assertEquals("published", draftStatus());
        assertEquals("admin", r.versions.get(1).publishedBy);
    }

    @Test void anAdminCanEndThePublishedVersionAndTakeTheEndBack() {
        var v1 = r.versions.get(0);
        var end = RequirementRulesTest.days(-1);
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.setEnd("R1", new AdminService.EndInput(end, " "), "admin")), "a reason is needed");
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.setEnd("R1", new AdminService.EndInput("2026-02-31", "x"), "admin")));
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.setEnd("R1", new AdminService.EndInput(RequirementRulesTest.days(-31), "x"), "admin")), "before it took effect");
        assertEquals(HttpStatus.CONFLICT, status(() -> service.setEnd("R1", new AdminService.EndInput("", null), "admin")), "nothing to take back");
        assertEquals("ended", service.setEnd("R1", new AdminService.EndInput(end, " กฎหมายถูกยกเลิก "), "admin").get("state"));
        assertEquals("กฎหมายถูกยกเลิก", v1.endNote); assertEquals("admin", v1.endedBy);
        assertEquals("c", v1.conditions, "the content of the published version is unchanged");
        assertEquals("active", service.setEnd("R1", new AdminService.EndInput(null, null), "admin").get("state"));
        assertNull(v1.endsOn); assertNull(v1.endedBy);

        service.setEnd("R1", new AdminService.EndInput(end, "x"), "admin");
        service.discardDraft("R1");
        service.createDraft("R1", "admin");
        assertNull(r.versions.get(1).endsOn, "a new draft does not copy the end date");
    }

    @Test void aFormLinkMustBeAGovernmentPage() {
        service.updateDocuments("R1", List.of(new RequiredDocument("ใบอนุญาต", "", true, "กรมวิชาการเกษตร", " https://www.doa.go.th/form "),
                new RequiredDocument("สำเนาบัตรประชาชน", "", true, "", null)));
        var docs = r.versions.get(1).documents;
        assertEquals("https://www.doa.go.th/form", docs.get(0).formUrl);
        assertEquals("", docs.get(1).formUrl, "no link is allowed");
        for (String bad : List.of("https://example.com/form", "https://doa.go.th.example.com/x", "javascript:alert(1)", "ftp://www.doa.go.th/f", "not a url"))
            assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.updateDocuments("R1", List.of(new RequiredDocument("ใบอนุญาต", "", true, "", bad)))), bad);
    }

    @Test void documentsKeepMandatoryAndIssuingAgency() {
        service.updateDocuments("R1", List.of(new RequiredDocument(" ใบรับรองสุขอนามัยพืช ", " ฉบับจริง ", true, " กรมวิชาการเกษตร "),
                new RequiredDocument("สำเนาบัตรประชาชน", null, false, null)));
        var docs = r.versions.get(1).documents;
        assertEquals("ใบรับรองสุขอนามัยพืช", docs.get(0).name);
        assertTrue(docs.get(0).mandatory); assertEquals("กรมวิชาการเกษตร", docs.get(0).issuingAgency);
        assertFalse(docs.get(1).mandatory, "a document can be marked as not mandatory");
        assertEquals("", docs.get(1).issuingAgency); assertEquals("", docs.get(1).note);
        String longAgency = "ก".repeat(1000);
        service.updateDocuments("R1", List.of(new RequiredDocument("x", "", true, longAgency)));
        assertEquals(longAgency, r.versions.get(1).documents.get(0).issuingAgency, "no length limit (the database document gives none)");
    }

    @Test void draftKeepsAPlainSummaryOnePointPerLine() {
        var d = r.versions.get(1); d.title = "ขาย"; d.conditions = "ตามมาตรา 33"; d.jurisdiction = "TH"; d.permit = "conditional";
        service.updateDraft("R1", new AdminService.DraftFields(null, null, null, null, null, null, null,
                "  แลกเปลี่ยนใช้เอง → ไม่ต้องขออนุญาต \n\n แลกเปลี่ยนเพื่อการค้า → ต้องมีหนังสืออนุญาต "));
        String two = "แลกเปลี่ยนใช้เอง → ไม่ต้องขออนุญาต\nแลกเปลี่ยนเพื่อการค้า → ต้องมีหนังสืออนุญาต";
        assertEquals(two, r.versions.get(1).plainSummary);
        service.updateDraft("R1", new AdminService.DraftFields(null, null, null, null, null, null, "แก้หมายเหตุ"));
        assertEquals(two, r.versions.get(1).plainSummary, "left out = kept");
        service.updateDraft("R1", new AdminService.DraftFields(null, null, null, null, null, null, null, " "));
        assertEquals("", r.versions.get(1).plainSummary, "optional, and it can be cleared");
    }

    @Test void referencesKeepTheSection() {
        when(rules.lawExists("L10")).thenReturn(true);
        when(rules.findAllReferences()).thenReturn(List.of());
        var saved = new java.util.ArrayList<th.ac.ipm.auth.plantcheck.model.LegalReference>();
        doAnswer(i -> saved.add(i.getArgument(0))).when(rules).insertReference(any());
        when(mockSequences.next(anyString(), any())).thenReturn(1, 2, 3);
        serviceWithSeq.createReference(new AdminService.ReferenceInput("law", "พ.ร.บ.พันธุ์พืช", "L10", null, " มาตรา 14 วรรคหนึ่ง "));
        assertEquals("มาตรา 14 วรรคหนึ่ง", saved.get(0).section);
        serviceWithSeq.createReference(new AdminService.ReferenceInput("external", "ประกาศ", null, "https://www.doa.go.th/x"));
        assertEquals("", saved.get(1).section, "the section is optional");
        String many = "มาตรา 1 ".repeat(200).trim();
        serviceWithSeq.createReference(new AdminService.ReferenceInput("law", "x", "L10", null, many));
        assertEquals(many, saved.get(2).section, "no length limit (the database document gives none)");
    }

    @Test void reviewNeedsThePublishCheckToPass() {
        r.versions.get(1).title = " ";
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.review("R1")));
        assertEquals("draft", draftStatus());
    }
}
