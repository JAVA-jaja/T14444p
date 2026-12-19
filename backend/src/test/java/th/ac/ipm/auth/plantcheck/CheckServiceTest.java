package th.ac.ipm.auth.plantcheck;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.platform.PlantDirectory;
import th.ac.ipm.auth.plantcheck.model.Applicability;
import th.ac.ipm.auth.plantcheck.model.LegalReference;
import th.ac.ipm.auth.plantcheck.model.RequiredDocument;
import th.ac.ipm.auth.plantcheck.model.Requirement;
import th.ac.ipm.auth.plantcheck.model.RequirementVersion;
import th.ac.ipm.auth.plantcheck.model.SavedCheck;
import th.ac.ipm.auth.plantcheck.service.CheckStore;
import th.ac.ipm.auth.plantcheck.service.LawReader;
import th.ac.ipm.auth.plantcheck.service.RuleStore;
import th.ac.ipm.auth.plantcheck.service.CheckService;
import th.ac.ipm.auth.plantcheck.service.CheckService.CheckInput;
import th.ac.ipm.auth.plantcheck.service.RequirementRules;

/** Farmer side U2–U5: matching, "strictest wins", warnings, server-side re-check on save. */
class CheckServiceTest {
    static final String RICE = "PLT-000123", DURIAN = "PLT-000502";
    RuleStore rules = mock(RuleStore.class);
    CheckStore checks = mock(CheckStore.class);
    CheckService service = new CheckService(rules, checks, PlantDirectory.demo());
    List<Requirement> all = new ArrayList<>();

    static String days(int n) { return LocalDate.parse(RequirementRules.today()).plusDays(n).toString(); }

    Requirement add(String id, String code, String jurisdiction, String permit, String effectiveFrom, String plantId, List<String> activities,
                    List<String> varietyIds, List<String> countries) {
        RequirementVersion v = new RequirementVersion();
        v.uuid = id + "-v1"; v.no = 1; v.status = "published"; v.effectiveFrom = effectiveFrom; v.title = code; v.conditions = "c";
        v.jurisdiction = jurisdiction; v.permit = permit;
        Applicability a = new Applicability();
        a.plantId = plantId; a.activities = activities; a.varietyIds = varietyIds; a.countries = countries;
        v.applicability = new ArrayList<>(List.of(a));
        v.documents = new ArrayList<>(List.of(new RequiredDocument("บัตรประชาชน", "")));
        v.referenceIds = new ArrayList<>(List.of("REF-1"));
        Requirement r = new Requirement(); r.id = id; r.code = code; r.versions = new ArrayList<>(List.of(v));
        all.add(r);
        return r;
    }

    @BeforeEach void setUp() {
        LegalReference ref = new LegalReference(); ref.id = "REF-1"; ref.kind = "external"; ref.title = "อ้างอิง"; ref.url = "https://example.org";
        when(rules.findAllReferences()).thenReturn(List.of(ref));
        when(rules.findAll()).thenReturn(all);
        when(checks.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @SuppressWarnings("unchecked") static List<Map<String, Object>> items(Map<String, Object> r) { return (List<Map<String, Object>>) r.get("items"); }
    @SuppressWarnings("unchecked") static List<String> warnings(Map<String, Object> r) { return (List<String>) r.get("warnings"); }

    @Test void strictestPermitWinsAndRequiredComesFirst() {
        add("R1", "PR-001", "TH", "conditional", days(-1), RICE, List.of("sell"), null, null);
        add("R2", "PR-002", "TH", "required", days(-1), RICE, List.of("sell"), null, null);
        add("R3", "PR-003", "TH", "required", days(-1), RICE, List.of("export"), null, null); // other activity
        var r = service.evaluate(new CheckInput(RICE, "sell", null, null));
        assertEquals("required", r.get("overall"));
        assertEquals(List.of("PR-002", "PR-001"), items(r).stream().map(i -> i.get("code")).toList());
        // one document needed by both requirements is listed once
        assertEquals(1, ((List<?>) r.get("documents")).size());
    }

    @Test void nothingFoundIsNoneNeverNotRequired() {
        add("R1", "PR-001", "TH", "required", days(5), RICE, List.of("sell"), null, null); // not yet effective
        var r = service.evaluate(new CheckInput(RICE, "sell", null, null));
        assertEquals("none", r.get("overall"));
        assertTrue(items(r).isEmpty());
    }

    @Test void varietySpecificRequirementsWarnWhenVarietyMissingOrNotMatching() {
        add("R1", "PR-001", "TH", "required", days(-1), RICE, List.of("sell"), List.of("VAR-123-01"), null);
        assertTrue(service.needsVariety(RICE, "sell"));
        assertTrue(warnings(service.evaluate(new CheckInput(RICE, "sell", null, null))).get(0).contains("ไม่ได้ระบุพันธุ์"));
        assertEquals(1, items(service.evaluate(new CheckInput(RICE, "sell", "VAR-123-01", null))).size());
        var other = service.evaluate(new CheckInput(RICE, "sell", "VAR-123-02", null));
        assertTrue(items(other).isEmpty());
        assertTrue(warnings(other).stream().anyMatch(w -> w.contains("พันธุ์ที่ระบุไม่ตรง")));
    }

    @Test void varietyStatusRequirementsOfferTheVarietyField() {
        String cassava = "PLT-000450"; // no varieties in the demo registry
        add("R1", "PR-001", "TH", "not_required", days(-1), RICE, List.of("keep_seed"), null, null).versions.get(0).checksVarietyStatus = true;
        add("R2", "PR-002", "TH", "not_required", days(-1), cassava, List.of("keep_seed"), null, null).versions.get(0).checksVarietyStatus = true;
        assertFalse(service.needsVariety(RICE, "keep_seed"), "applies to every variety");
        assertTrue(service.varietyStatusMatters(RICE, "keep_seed"));
        assertFalse(service.varietyStatusMatters(RICE, "sell"));
        var withVariety = service.evaluate(new CheckInput(RICE, "keep_seed", "VAR-123-01", null));
        assertNotNull(withVariety.get("varietyStatus"));
        assertTrue(warnings(withVariety).stream().noneMatch(w -> w.contains("พันธุ์")));
        assertTrue(warnings(service.evaluate(new CheckInput(RICE, "keep_seed", null, null))).stream().anyMatch(w -> w.contains("ระบุพันธุ์เพื่อดูสถานะ")));
        assertTrue(warnings(service.evaluate(new CheckInput(cassava, "keep_seed", null, null))).stream().anyMatch(w -> w.contains("ยังไม่มีรายชื่อพันธุ์ของมันสำปะหลัง")));
    }

    @Test void exportNeedsCountryAndWarnsWhenDestinationHasNoRules() {
        add("R1", "PR-001", "DEST", "required", days(-1), DURIAN, List.of("export"), null, List.of("CN"));
        var ex = assertThrows(ResponseStatusException.class, () -> service.evaluate(new CheckInput(DURIAN, "export", null, null)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals(1, items(service.evaluate(new CheckInput(DURIAN, "export", null, "CN"))).size());
        var jp = service.evaluate(new CheckInput(DURIAN, "export", null, "JP"));
        assertTrue(items(jp).isEmpty());
        assertTrue(warnings(jp).stream().anyMatch(w -> w.contains("ญี่ปุ่น")));
        var fr = service.evaluate(new CheckInput(DURIAN, "export", null, "FR")); // any ISO 3166-1 country, not only the first 6
        assertTrue(warnings(fr).stream().anyMatch(w -> w.contains("ฝรั่งเศส")));
        for (String bad : List.of("TH", "ZZ")) {
            var e = assertThrows(ResponseStatusException.class, () -> service.evaluate(new CheckInput(DURIAN, "export", null, bad)));
            assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
        }
    }

    @Test void rejectsUnknownPlantOrActivity() {
        assertThrows(ResponseStatusException.class, () -> service.evaluate(new CheckInput("PLT-999", "sell", null, null)));
        assertThrows(ResponseStatusException.class, () -> service.evaluate(new CheckInput(RICE, "steal", null, null)));
    }

    @Test void eachItemShowsWhereItComesFromAndTheCitedWording() {
        LawReader lawTable = mock(LawReader.class);
        CheckService withLaws = new CheckService(rules, checks, PlantDirectory.demo(), lawTable);
        var law = new LawReader.LawInfo("L10", "พระราชบัญญัติพันธุ์พืช พ.ศ. 2518", "ใช้บังคับ", "สำนักงานคณะกรรมการกฤษฎีกา",
                "https://searchlaw.ocs.go.th/x", 1, "1975-02-19", "2023-06-22", "นำเข้าจากสำนักงานคณะกรรมการกฤษฎีกา", null,
                "มาตรา ๑๒ ให้รัฐมนตรีประกาศ\n\nมาตรา ๑๔ ห้ามมิให้ผู้ใดขาย");
        when(lawTable.law("L10")).thenReturn(Optional.of(law));
        when(lawTable.states()).thenReturn(Map.of("L10", new LawReader.LawState("L10", law.name(), law.status(), "2020-01-01T00:00:00+07:00",
                1, "2020-01-01T00:00:00+07:00", "2023-06-22", "2030-01-01T00:00:00+07:00"))); // edited after publishing

        LegalReference ref = new LegalReference(); ref.id = "REF-2"; ref.kind = "law"; ref.lawId = "L10";
        ref.title = "พระราชบัญญัติพันธุ์พืช พ.ศ. 2518 มาตรา 12 มาตรา 14 และมาตรา 99";
        RequirementVersion v = add("R1", "PR-001", "TH", "required", days(-1), RICE, List.of("sell"), null, null).versions.get(0);
        v.referenceCopies = List.of(ref); v.publishedAt = "2026-01-01T00:00:00+07:00"; v.lawsReviewedAt = "2026-02-01T00:00:00+07:00";
        v.publishedBy = "admin"; v.note = "ตรวจกับรายชื่อของกรมวิชาการเกษตร";

        var item = items(withLaws.evaluate(new CheckInput(RICE, "sell", null, null))).get(0);
        assertEquals("2026-02-01T00:00:00+07:00", item.get("dataAsOf"), "the later of publishing and the last law review");
        assertEquals("ตรวจกับรายชื่อของกรมวิชาการเกษตร", item.get("sourceNote"));
        assertEquals("admin", item.get("publishedBy"));
        assertEquals(1, ((List<?>) item.get("lawAlerts")).size(), "the cited law changed after the data date");
        @SuppressWarnings("unchecked") Map<String, Object> r = ((List<Map<String, Object>>) item.get("references")).get(0);
        @SuppressWarnings("unchecked") Map<String, Object> info = (Map<String, Object>) r.get("law");
        assertEquals(1, info.get("versionNo")); assertEquals("https://searchlaw.ocs.go.th/x", info.get("sourceUrl"));
        assertEquals("2023-06-22", info.get("effectiveOn"));
        @SuppressWarnings("unchecked") List<Map<String, Object>> sections = (List<Map<String, Object>>) r.get("sections");
        assertEquals(List.of("12", "14"), sections.stream().map(s -> s.get("key")).toList(), "มาตรา 99 is not in the stored text, so it is left out");
        assertEquals("มาตรา ๑๔ ห้ามมิให้ผู้ใดขาย", sections.get(1).get("text"));
    }

    @Test void documentsShowMandatoryAndIssuingAgencyAndTheSummaryKeepsTheStrictest() {
        RequirementVersion a = add("R1", "PR-001", "TH", "required", days(-1), RICE, List.of("sell"), null, null).versions.get(0);
        a.documents = new ArrayList<>(List.of(new RequiredDocument("ใบรับรอง", "", false, "กรมวิชาการเกษตร")));
        RequirementVersion b = add("R2", "PR-002", "TH", "required", days(-1), RICE, List.of("sell"), null, null).versions.get(0);
        b.documents = new ArrayList<>(List.of(new RequiredDocument("ใบรับรอง", "", true, "กรมวิชาการเกษตร")));
        var r = service.evaluate(new CheckInput(RICE, "sell", null, null));
        @SuppressWarnings("unchecked") Map<String, Object> first = ((List<Map<String, Object>>) items(r).get(0).get("documents")).get(0);
        assertEquals(false, first.get("mandatory")); assertEquals("กรมวิชาการเกษตร", first.get("issuingAgency"));
        @SuppressWarnings("unchecked") List<Map<String, Object>> all = (List<Map<String, Object>>) r.get("documents");
        assertEquals(1, all.size());
        assertEquals(true, all.get(0).get("mandatory"), "needed by one requirement = needed");
        assertEquals(List.of("PR-001", "PR-002"), all.get(0).get("from"));
    }

    @Test void termsTheCitedLawDefinesAreExplainedWithItsOwnWords() {
        LawReader lawReader = mock(LawReader.class);
        CheckService withLaws = new CheckService(rules, checks, PlantDirectory.demo(), lawReader);
        when(lawReader.law("L9")).thenReturn(Optional.of(new LawReader.LawInfo("L9", "พ.ร.บ.คุ้มครองพันธุ์พืช", "ใช้บังคับ", null, null, 1, null, null, null, null,
                "มาตรา ๓ ในพระราชบัญญัตินี้\n“พืช” หมายความว่า สิ่งมีชีวิตในอาณาจักรพืช\n“ส่วนขยายพันธุ์” หมายความว่า ส่วนของพืชที่ทำให้เกิดต้นใหม่ได้\n“ชุมชน” หมายความว่า กลุ่มของประชาชน\n\nมาตรา ๓๓ ผู้ทรงสิทธิ")));
        when(lawReader.states()).thenReturn(Map.of());
        LegalReference ref = new LegalReference(); ref.id = "REF-1"; ref.kind = "law"; ref.lawId = "L9"; ref.title = "พ.ร.บ.คุ้มครองพันธุ์พืช มาตรา 33";
        RequirementVersion v = add("R1", "PR-001", "TH", "required", days(-1), RICE, List.of("sell"), null, null).versions.get(0);
        v.referenceCopies = List.of(ref);
        v.conditions = "การขายส่วนขยายพันธุ์ของพืชต้องได้รับอนุญาตจากผู้ทรงสิทธิ";
        @SuppressWarnings("unchecked") List<Map<String, Object>> terms = (List<Map<String, Object>>) items(withLaws.evaluate(new CheckInput(RICE, "sell", null, null))).get(0).get("terms");
        assertEquals(List.of("ส่วนขยายพันธุ์", "พืช"), terms.stream().map(t -> t.get("term")).toList(), "only terms in the text, longest first; ชุมชน is not used");
        assertEquals("ส่วนของพืชที่ทำให้เกิดต้นใหม่ได้", terms.get(0).get("meaning"));
        assertEquals("มาตรา 3", terms.get(0).get("section"));
        assertEquals("L9", terms.get(0).get("lawId"));
    }

    @Test void eachItemCarriesThePlainSummary() {
        RequirementVersion v = add("R1", "PR-001", "TH", "required", days(-1), RICE, List.of("sell"), null, null).versions.get(0);
        v.plainSummary = "ขาย → ต้องขออนุญาต";
        assertEquals("ขาย → ต้องขออนุญาต", items(service.evaluate(new CheckInput(RICE, "sell", null, null))).get(0).get("plainSummary"));
        v.plainSummary = null;
        assertEquals("", items(service.evaluate(new CheckInput(RICE, "sell", null, null))).get(0).get("plainSummary"), "none = empty");
    }

    @Test void theDocumentSummaryKeepsEachRequirementsCondition() {
        RequirementVersion a = add("R1", "PR-001", "TH", "required", days(-1), RICE, List.of("sell"), null, null).versions.get(0);
        a.documents = new ArrayList<>(List.of(new RequiredDocument("หนังสืออนุญาต", "เฉพาะการแลกเปลี่ยนเพื่อการค้า", true, "")));
        RequirementVersion b = add("R2", "PR-002", "TH", "required", days(-1), RICE, List.of("sell"), null, null).versions.get(0);
        b.documents = new ArrayList<>(List.of(new RequiredDocument("หนังสืออนุญาต", null, true, "")));
        @SuppressWarnings("unchecked") List<Map<String, Object>> all = (List<Map<String, Object>>) service.evaluate(new CheckInput(RICE, "sell", null, null)).get("documents");
        assertEquals(List.of(Map.of("code", "PR-001", "note", "เฉพาะการแลกเปลี่ยนเพื่อการค้า"), Map.of("code", "PR-002", "note", "")),
                all.get(0).get("uses"), "one line per requirement with its own note");
    }

    @Test void theSectionFieldAlsoNamesSectionsToShow() {
        LawReader lawReader = mock(LawReader.class);
        CheckService withLaws = new CheckService(rules, checks, PlantDirectory.demo(), lawReader);
        when(lawReader.law("L9")).thenReturn(Optional.of(new LawReader.LawInfo("L9", "พ.ร.บ.คุ้มครองพันธุ์พืช", "ใช้บังคับ", null, null, 1, null, null, null, null,
                "มาตรา ๓๓ ผู้ทรงสิทธิ\n\nมาตรา ๓๔ ในการขาย")));
        when(lawReader.states()).thenReturn(Map.of());
        LegalReference ref = new LegalReference(); ref.id = "REF-1"; ref.kind = "law"; ref.lawId = "L9"; ref.title = "พ.ร.บ.คุ้มครองพันธุ์พืช"; ref.section = "มาตรา 34";
        add("R1", "PR-001", "TH", "required", days(-1), RICE, List.of("sell"), null, null).versions.get(0).referenceCopies = List.of(ref);
        @SuppressWarnings("unchecked") Map<String, Object> out = ((List<Map<String, Object>>) items(withLaws.evaluate(new CheckInput(RICE, "sell", null, null))).get(0).get("references")).get(0);
        assertEquals("มาตรา 34", out.get("section"));
        @SuppressWarnings("unchecked") List<Map<String, Object>> sections = (List<Map<String, Object>>) out.get("sections");
        assertEquals(List.of("34"), sections.stream().map(x -> x.get("key")).toList());
    }

    @Test void worksWithoutTheLawRepository() {
        RequirementVersion v = add("R1", "PR-001", "TH", "required", days(-1), RICE, List.of("sell"), null, null).versions.get(0);
        v.publishedAt = "2026-01-01T00:00:00+07:00";
        var item = items(service.evaluate(new CheckInput(RICE, "sell", null, null))).get(0);
        assertEquals("2026-01-01T00:00:00+07:00", item.get("dataAsOf"));
        assertEquals(List.of(), item.get("lawAlerts"));
        @SuppressWarnings("unchecked") Map<String, Object> r = ((List<Map<String, Object>>) item.get("references")).get(0);
        assertNull(r.get("law")); assertNull(r.get("sections"));
    }

    @Test void historyKeepsTheNameOfAVarietyTheRegistryNoLongerHas() {
        var record = new th.ac.ipm.auth.plantcheck.db.CheckRecord();
        record.id = "c1"; record.userId = "farmer"; record.plantId = RICE; record.activityType = "keep_seed"; record.varietyId = "GONE";
        var result = new th.ac.ipm.auth.plantcheck.db.CheckResult();
        result.overallStatus = "none"; result.varietyStatus = Map.of("varietyId", "GONE", "name", "พันธุ์เดิม");
        when(checks.find("c1", "farmer")).thenReturn(java.util.Optional.of(new CheckStore.Stored(record, result, List.of())));
        assertEquals("พันธุ์เดิม", ((Map<?, ?>) service.mine("farmer", "c1").result.get("input")).get("varietyName"));
    }

    @Test void saveRecomputesOnTheServerAndIgnoresTheClientsResult() {
        add("R1", "PR-001", "TH", "required", days(-1), RICE, List.of("sell"), null, null);
        Map<String, Object> forged = Map.of("input", Map.of("plantId", RICE, "activity", "sell"), "overall", "not_required", "items", List.of());
        SavedCheck s = service.save("farmer A", forged);
        assertEquals("farmer A", s.ownerId);
        assertEquals("required", s.result.get("overall"));
        verify(checks).save(argThat((CheckStore.Stored x) -> "farmer A".equals(x.record().userId) && x.items().size() == 1
                && "R1-v1".equals(x.items().get(0).ruleVersionId) && "required".equals(x.result().overallStatus)));
        assertThrows(ResponseStatusException.class, () -> service.save("farmer A", Map.of("overall", "x")));
    }
}
