package th.ac.ipm.auth.plantcheck.service;

import th.ac.ipm.auth.platform.PlantDirectory;
import th.ac.ipm.auth.platform.Sequences;
import static th.ac.ipm.auth.plantcheck.service.RequirementRules.blank;
import static th.ac.ipm.auth.plantcheck.service.RequirementRules.draftOf;
import static th.ac.ipm.auth.plantcheck.service.RequirementRules.effectiveVersion;
import static th.ac.ipm.auth.plantcheck.service.RequirementRules.latestOf;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.plantcheck.model.Applicability;
import th.ac.ipm.auth.plantcheck.model.LegalReference;
import th.ac.ipm.auth.plantcheck.model.RequiredDocument;
import th.ac.ipm.auth.plantcheck.model.Requirement;
import th.ac.ipm.auth.plantcheck.model.RequirementVersion;

/** Administrator side (U8–U13). Every edit goes into the requirement's single draft version;
 *  published versions are never changed. Responses have the same shape as the frontend demo. */
@Service
public class AdminService {
    /** Fields of a draft that U8 / U12 may change. */
    public record DraftFields(String title, String jurisdiction, String permit, Boolean checksVarietyStatus,
                              String conditions, String effectiveFrom, String note, String plainSummary) {
        public DraftFields(String title, String jurisdiction, String permit, Boolean checksVarietyStatus, String conditions, String effectiveFrom, String note) {
            this(title, jurisdiction, permit, checksVarietyStatus, conditions, effectiveFrom, note, null);
        }
    }
    /** Last day of use and the reason; no date = take the end date away. */
    public record EndInput(String endsOn, String note) { }
    public record ReferenceInput(String kind, String title, String lawId, String url, String section) {
        public ReferenceInput(String kind, String title, String lawId, String url) { this(kind, title, lawId, url, null); }
    }

    private static final Pattern URL = Pattern.compile("^https?://\\S+\\.\\S+");
    private static final Pattern DATE = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");

    private final RuleStore requirements;
    private final PlantDirectory plants;
    private final ObjectMapper json;
    private final Sequences sequences;
    private final LawReader laws;

    public AdminService(RuleStore requirements, PlantDirectory plants, ObjectMapper json, Sequences sequences, LawReader laws) {
        this.requirements = requirements; this.plants = plants; this.json = json; this.sequences = sequences; this.laws = laws;
    }

    private static ResponseStatusException error(HttpStatus status, String message) { return new ResponseStatusException(status, message); }

    private Requirement mustGet(String id) {
        return requirements.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "ไม่พบข้อมูลข้อกำหนดนี้ในระบบ"));
    }
    /** The draft to edit. Editing a reviewed draft sends it back to draft: it must be reviewed again before publishing. */
    private static RequirementVersion editable(Requirement r) {
        RequirementVersion d = mustDraft(r);
        d.status = RequirementRules.DRAFT;
        return d;
    }
    private static RequirementVersion mustDraft(Requirement r) {
        return draftOf(r).orElseThrow(() -> error(HttpStatus.CONFLICT, "ข้อกำหนดนี้ไม่มีเวอร์ชันร่าง เวอร์ชันที่เผยแพร่แล้วแก้ไขไม่ได้ กรุณาสร้างร่างก่อน"));
    }

    /* ---------------- views ---------------- */
    /** Row of the list / dashboard: shows the version an Admin works on (the draft if any, else the latest). */
    private Map<String, Object> listRow(Requirement r, Map<String, LawReader.LawState> lawStates) {
        RequirementVersion work = draftOf(r).orElse(latestOf(r));
        RequirementVersion inUse = effectiveVersion(r).orElse(null);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.id); m.put("code", r.code); m.put("title", work.title); m.put("jurisdiction", work.jurisdiction);
        m.put("permit", work.permit); m.put("state", RequirementRules.requirementState(r));
        m.put("inUseNo", inUse == null ? null : inUse.no); m.put("inUseFrom", inUse == null ? null : inUse.effectiveFrom);
        m.put("draftNo", draftOf(r).map(v -> v.no).orElse(null)); m.put("latestNo", latestOf(r).no);
        m.put("plantIds", new ArrayList<>(new LinkedHashSet<>(work.applicability.stream().map(a -> a.plantId).toList())));
        m.put("activities", new ArrayList<>(new LinkedHashSet<>(work.applicability.stream().flatMap(a -> a.activities.stream()).toList())));
        m.put("documentCount", work.documents.size()); m.put("referenceCount", work.referenceIds.size());
        m.put("lawAlerts", LawChangeAlerts.of(r, lawStates));
        return m;
    }

    /** One requirement with every version (newest first), each with its state. */
    public Map<String, Object> detail(Requirement r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.id); m.put("code", r.code); m.put("state", RequirementRules.requirementState(r));
        m.put("lawAlerts", LawChangeAlerts.of(r, laws.states()));
        m.put("lawAlertVersionNo", LawChangeAlerts.watched(r).map(v -> v.no).orElse(null));
        m.put("versions", r.versions.stream().sorted(Comparator.comparingInt((RequirementVersion v) -> v.no).reversed()).map(v -> {
            Map<String, Object> vm = json.convertValue(v, new TypeReference<LinkedHashMap<String, Object>>() { });
            vm.put("state", RequirementRules.versionState(r, v));
            return vm;
        }).toList());
        return m;
    }

    /* ---------------- dashboard ---------------- */
    public Map<String, Object> summary() {
        List<Requirement> all = requirements.findAll();
        Map<String, LawReader.LawState> lawStates = laws.states();
        List<Map<String, Object>> rows = all.stream().map(r -> listRow(r, lawStates)).toList();
        Map<String, Object> counts = new LinkedHashMap<>();
        for (String s : List.of("active", "scheduled", "ended", "unpublished")) counts.put(s, rows.stream().filter(x -> s.equals(x.get("state"))).count());
        counts.put("withDraft", rows.stream().filter(x -> x.get("draftNo") != null).count());
        List<Map<String, Object>> latest = new ArrayList<>();
        for (Requirement r : all) {
            for (RequirementVersion v : r.versions) {
                if (!"published".equals(v.status)) continue;
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", r.id); m.put("code", r.code); m.put("title", v.title); m.put("no", v.no);
                m.put("effectiveFrom", v.effectiveFrom); m.put("publishedAt", v.publishedAt); m.put("state", RequirementRules.versionState(r, v));
                latest.add(m);
            }
        }
        latest.sort(Comparator.comparing((Map<String, Object> m) -> String.valueOf(m.get("publishedAt"))).reversed());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("total", rows.size()); out.put("counts", counts);
        out.put("missing", rows.stream().filter(x -> (int) x.get("documentCount") == 0 || (int) x.get("referenceCount") == 0).toList());
        out.put("latestPublished", latest.stream().limit(5).toList());
        out.put("lawChanged", rows.stream().filter(x -> !((List<?>) x.get("lawAlerts")).isEmpty()).toList());
        return out;
    }

    /* ---------------- U8: requirements ---------------- */
    public List<Map<String, Object>> list() {
        Map<String, LawReader.LawState> lawStates = laws.states();
        return requirements.findAll().stream().sorted(Comparator.comparingInt(r -> number(r.id))).map(r -> listRow(r, lawStates)).toList();
    }
    public Map<String, Object> get(String id) { return detail(mustGet(id)); }

    private static void checkBasic(String title, String conditions, String jurisdiction, String permit, String effectiveFrom) {
        if (blank(title) || blank(conditions) || blank(jurisdiction) || blank(permit)) throw error(HttpStatus.BAD_REQUEST, "ข้อมูลข้อกำหนดไม่ครบถ้วน");
        if (!RequirementRules.JURISDICTIONS.contains(jurisdiction) || !RequirementRules.PERMITS.contains(permit)) throw error(HttpStatus.BAD_REQUEST, "ข้อมูลข้อกำหนดไม่ถูกต้อง");
        if (!blank(effectiveFrom) && !DATE.matcher(effectiveFrom).matches()) throw error(HttpStatus.BAD_REQUEST, "วันที่มีผลบังคับใช้ไม่ถูกต้อง");
    }

    /** New requirement = draft version 1. */
    public Map<String, Object> create(DraftFields f, String user) {
        if (f == null) throw error(HttpStatus.BAD_REQUEST, "ข้อมูลข้อกำหนดไม่ครบถ้วน");
        checkBasic(f.title(), f.conditions(), f.jurisdiction(), f.permit(), f.effectiveFrom());
        int nextId = sequences.next("plant.requirement", () -> requirements.findAll().stream().mapToInt(r -> Math.max(number(r.id), number(r.code))).max().orElse(0));
        RequirementVersion d = new RequirementVersion();
        d.no = 1; d.status = "draft"; d.createdAt = RequirementRules.now(); d.createdBy = user;
        d.title = f.title().trim(); d.jurisdiction = f.jurisdiction(); d.permit = f.permit();
        d.checksVarietyStatus = Boolean.TRUE.equals(f.checksVarietyStatus()); d.conditions = f.conditions().trim();
        d.effectiveFrom = blank(f.effectiveFrom()) ? "" : f.effectiveFrom();
        d.note = blank(f.note()) ? "ฉบับแรก" : f.note().trim();
        d.plainSummary = plain(f.plainSummary());
        Requirement r = new Requirement();
        r.id = "R" + nextId; r.code = String.format("PR-%03d", nextId); r.versions.add(d);
        requirements.insert(r);
        return Map.of("id", r.id);
    }

    /** Plain summary as stored: trimmed lines, empty lines dropped ("" = none). */
    static String plain(String text) {
        if (text == null) return "";
        return text.lines().map(String::trim).filter(l -> !l.isEmpty()).collect(java.util.stream.Collectors.joining("\n"));
    }

    /** U12: a new draft is a copy of the latest version (only one draft at a time). */
    public Map<String, Object> createDraft(String id, String user) {
        Requirement r = mustGet(id);
        draftOf(r).ifPresent(d -> { throw error(HttpStatus.CONFLICT, "มีร่างฉบับที่ " + d.no + " อยู่แล้ว"); });
        RequirementVersion copy = json.convertValue(latestOf(r), RequirementVersion.class);
        copy.no = latestOf(r).no + 1; copy.status = "draft"; copy.createdAt = RequirementRules.now(); copy.createdBy = user;
        copy.publishedAt = null; copy.publishedBy = null; copy.note = "";
        copy.endsOn = null; copy.endNote = null; copy.endedAt = null; copy.endedBy = null; // a new version starts without an end date
        r.versions.add(copy);
        return detail(requirements.save(r));
    }

    /** U8 / U12: basic fields, effective date and change note of the draft. Fields left out are kept. */
    public Map<String, Object> updateDraft(String id, DraftFields f) {
        Requirement r = mustGet(id);
        RequirementVersion d = editable(r);
        if (f == null) throw error(HttpStatus.BAD_REQUEST, "ข้อมูลข้อกำหนดไม่ครบถ้วน");
        String title = f.title() != null ? f.title().trim() : d.title;
        String conditions = f.conditions() != null ? f.conditions().trim() : d.conditions;
        String jurisdiction = f.jurisdiction() != null ? f.jurisdiction() : d.jurisdiction;
        String permit = f.permit() != null ? f.permit() : d.permit;
        String effectiveFrom = f.effectiveFrom() != null ? f.effectiveFrom().trim() : d.effectiveFrom;
        checkBasic(title, conditions, jurisdiction, permit, effectiveFrom);
        d.title = title; d.conditions = conditions; d.jurisdiction = jurisdiction; d.permit = permit; d.effectiveFrom = effectiveFrom;
        if (f.checksVarietyStatus() != null) d.checksVarietyStatus = f.checksVarietyStatus();
        if (f.note() != null) d.note = f.note().trim();
        if (f.plainSummary() != null) d.plainSummary = plain(f.plainSummary());
        if ("TH".equals(d.jurisdiction)) d.applicability.forEach(a -> a.countries = null);
        return detail(requirements.save(r));
    }

    /** U9: plants / varieties / activities / destination countries of the draft. */
    public Map<String, Object> updateApplicability(String id, List<Applicability> rows) {
        Requirement r = mustGet(id);
        RequirementVersion d = editable(r);
        if (rows == null || rows.isEmpty()) throw error(HttpStatus.BAD_REQUEST, "กรุณากำหนดชนิดพืชและกิจกรรมอย่างน้อย 1 รายการ");
        boolean dest = "DEST".equals(d.jurisdiction);
        List<Applicability> clean = new ArrayList<>();
        for (Applicability a : rows) {
            if (a == null || !plants.plantExists(a.plantId) || a.activities == null || a.activities.isEmpty()) throw error(HttpStatus.BAD_REQUEST, "กรุณาเลือกชนิดพืชและกิจกรรมให้ครบถ้วน");
            if (!RequirementRules.ACTIVITIES.containsAll(a.activities)) throw error(HttpStatus.BAD_REQUEST, "กิจกรรมไม่ถูกต้อง");
            if (a.varietyIds != null && a.varietyIds.stream().anyMatch(v -> !plants.varietyOfPlant(a.plantId, v))) throw error(HttpStatus.BAD_REQUEST, "พันธุ์พืชไม่อยู่ในทะเบียนพันธุ์พืช");
            if (dest && (a.countries == null || a.countries.isEmpty() || a.activities.stream().anyMatch(x -> !"export".equals(x)))) throw error(HttpStatus.BAD_REQUEST, "ข้อกำหนดของประเทศปลายทางต้องเป็นกิจกรรมส่งออกและระบุประเทศ");
            if (a.countries != null && a.countries.stream().anyMatch(c -> !plants.countryExists(c))) throw error(HttpStatus.BAD_REQUEST, "ประเทศไม่ถูกต้อง");
            if (clean.stream().anyMatch(x -> x.plantId.equals(a.plantId))) throw error(HttpStatus.BAD_REQUEST, "ชนิดพืชซ้ำกัน");
            Applicability c = new Applicability();
            c.plantId = a.plantId; c.activities = List.copyOf(new LinkedHashSet<>(a.activities));
            c.varietyIds = a.varietyIds == null || a.varietyIds.isEmpty() ? null : List.copyOf(a.varietyIds);
            c.countries = dest ? List.copyOf(a.countries) : null;
            clean.add(c);
        }
        d.applicability = clean;
        return detail(requirements.save(r));
    }

    /** U10: documents the farmer must prepare (order kept, names unique). An empty list is allowed. */
    public Map<String, Object> updateDocuments(String id, List<RequiredDocument> docs) {
        Requirement r = mustGet(id);
        RequirementVersion d = editable(r);
        if (docs == null || docs.stream().anyMatch(x -> x == null || blank(x.name))) throw error(HttpStatus.BAD_REQUEST, "กรุณาระบุชื่อเอกสารให้ครบทุกรายการ");
        List<String> names = docs.stream().map(x -> x.name.trim()).toList();
        if (new LinkedHashSet<>(names).size() != names.size()) throw error(HttpStatus.BAD_REQUEST, "ชื่อเอกสารซ้ำกัน");
        d.documents = docs.stream().map(x -> new RequiredDocument(x.name.trim(), x.note == null ? "" : x.note.trim(), x.mandatory,
                x.issuingAgency == null ? "" : x.issuingAgency.trim(), officialFormUrl(x.formUrl))).toList();
        return detail(requirements.save(r));
    }

    /** A document's form link must be a page of a Thai government agency (http(s) on a .go.th host), so the farmer is only
     *  sent to the agency's own form. Empty means no link. */
    static String officialFormUrl(String url) {
        if (url == null || url.isBlank()) return "";
        String u = url.trim();
        try {
            java.net.URI uri = new java.net.URI(u);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(java.util.Locale.ROOT);
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(java.util.Locale.ROOT);
            if ((scheme.equals("https") || scheme.equals("http")) && (host.equals("go.th") || host.endsWith(".go.th"))) return u;
        } catch (java.net.URISyntaxException ignored) { /* reported below */ }
        throw error(HttpStatus.BAD_REQUEST, "ลิงก์แบบฟอร์มต้องเป็นหน้าเว็บของหน่วยงานรัฐ (ที่อยู่ลงท้ายด้วย .go.th) เช่น https://www.doa.go.th/…");
    }

    /** U11: legal references the draft cites. */
    public Map<String, Object> updateRequirementReferences(String id, List<String> ids) {
        Requirement r = mustGet(id);
        RequirementVersion d = editable(r);
        if (ids == null || ids.stream().anyMatch(x -> x == null || !requirements.referenceExists(x))) throw error(HttpStatus.BAD_REQUEST, "ไม่พบแหล่งอ้างอิงที่เลือก");
        d.referenceIds = List.copyOf(new LinkedHashSet<>(ids));
        return detail(requirements.save(r));
    }

    /** U12: discard the draft (a requirement that was never published keeps its first draft). */
    public Map<String, Object> discardDraft(String id) {
        Requirement r = mustGet(id);
        RequirementVersion d = mustDraft(r);
        if (r.versions.size() == 1) throw error(HttpStatus.CONFLICT, "ข้อกำหนดที่ยังไม่เคยเผยแพร่ต้องมีร่างอย่างน้อย 1 ฉบับ");
        r.versions.remove(d);
        return detail(requirements.save(r));
    }

    /* ---------------- U13: publish ---------------- */
    public List<Map<String, Object>> drafts() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Requirement r : requirements.findAll()) {
            draftOf(r).ifPresent(d -> {
                RequirementRules.PublishCheck check = RequirementRules.publishCheck(d);
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", r.id); m.put("code", r.code); m.put("title", d.title); m.put("no", d.no); m.put("status", d.status);
                m.put("effectiveFrom", d.effectiveFrom); m.put("createdAt", d.createdAt); m.put("note", d.note);
                m.put("errors", check.errors()); m.put("warnings", check.warnings());
                out.add(m);
            });
        }
        out.sort(Comparator.comparingInt(m -> number((String) m.get("id"))));
        return out;
    }

    /** Admin confirms the draft has been reviewed (DRAFT → REVIEWED). The publish check must pass first. */
    public Map<String, Object> review(String id) {
        Requirement r = mustGet(id);
        RequirementVersion d = mustDraft(r);
        if (RequirementRules.REVIEWED.equals(d.status)) throw error(HttpStatus.CONFLICT, "ร่างฉบับที่ " + d.no + " ตรวจทานแล้ว");
        List<String> errors = RequirementRules.publishCheck(d).errors();
        if (!errors.isEmpty()) throw error(HttpStatus.BAD_REQUEST, "ยังยืนยันการตรวจทานไม่ได้: " + String.join(", ", errors));
        d.status = RequirementRules.REVIEWED;
        return detail(requirements.save(r));
    }

    /** The Admin checked the changes of the cited laws and the version in use is still right: the alerts go away until
     *  a cited law changes again. (When the requirement must change, the Admin publishes a new version instead.) */
    public Map<String, Object> confirmLawChangesReviewed(String id, String user) {
        Requirement r = mustGet(id);
        RequirementVersion v = LawChangeAlerts.watched(r).orElseThrow(() -> error(HttpStatus.CONFLICT, "ข้อกำหนดนี้ยังไม่มีฉบับที่เผยแพร่"));
        if (LawChangeAlerts.of(v, laws.states()).isEmpty()) throw error(HttpStatus.CONFLICT, "ไม่มีการเปลี่ยนแปลงของกฎหมายที่อ้างอิงที่ต้องตรวจทาน");
        v.lawsReviewedAt = RequirementRules.now(); v.lawsReviewedBy = user;
        return detail(requirements.save(r));
    }

    /** REVIEWED → PUBLISHED. A draft that has not been reviewed (or was edited after the review) cannot be published. */
    public Map<String, Object> publish(String id, String user) {
        Requirement r = mustGet(id);
        RequirementVersion d = mustDraft(r);
        if (!RequirementRules.REVIEWED.equals(d.status)) throw error(HttpStatus.CONFLICT, "กรุณายืนยันการตรวจทานร่างฉบับที่ " + d.no + " ก่อนเผยแพร่");
        List<String> errors = RequirementRules.publishCheck(d).errors();
        if (!errors.isEmpty()) throw error(HttpStatus.BAD_REQUEST, "ยังเผยแพร่ไม่ได้: " + String.join(", ", errors));
        d.status = RequirementRules.PUBLISHED; d.publishedAt = RequirementRules.now(); d.publishedBy = user;
        return detail(requirements.save(r));
    }

    /** U12: the requirement stops being used after a date without a new version (e.g. the law was repealed). Sets, changes or
     *  (with no date) takes away the end date of the current version; everything else in a published version stays as it is. */
    public Map<String, Object> setEnd(String id, EndInput in, String user) {
        Requirement r = mustGet(id);
        RequirementVersion v = RequirementRules.currentVersion(r, RequirementRules.today())
                .orElseThrow(() -> error(HttpStatus.CONFLICT, "ข้อกำหนดนี้ยังไม่มีฉบับที่ใช้ตรวจสอบ จึงกำหนดวันสิ้นสุดไม่ได้"));
        if (in == null || blank(in.endsOn())) {
            if (blank(v.endsOn)) throw error(HttpStatus.CONFLICT, "ฉบับนี้ไม่มีวันสิ้นสุดให้ยกเลิก");
            v.endsOn = null; v.endNote = null; v.endedAt = null; v.endedBy = null;
            return detail(requirements.save(r));
        }
        String endsOn = in.endsOn().trim();
        try { java.time.LocalDate.parse(endsOn); } catch (java.time.format.DateTimeParseException e) { throw error(HttpStatus.BAD_REQUEST, "วันสิ้นสุดไม่ถูกต้อง"); }
        if (endsOn.compareTo(v.effectiveFrom) < 0) throw error(HttpStatus.BAD_REQUEST, "วันสิ้นสุดต้องไม่ก่อนวันที่มีผลบังคับใช้");
        if (blank(in.note())) throw error(HttpStatus.BAD_REQUEST, "กรุณาระบุเหตุผลที่สิ้นสุดการใช้");
        v.endsOn = endsOn; v.endNote = in.note().trim(); v.endedAt = RequirementRules.now(); v.endedBy = user;
        return detail(requirements.save(r));
    }

    /* ---------------- U11: legal reference list ---------------- */
    public List<Map<String, Object>> listReferences() {
        List<Requirement> all = requirements.findAll();
        return requirements.findAllReferences().stream().sorted(Comparator.comparingInt(x -> number(x.id))).map(ref -> {
            Map<String, Object> m = json.convertValue(ref, new TypeReference<LinkedHashMap<String, Object>>() { });
            m.put("usedBy", all.stream().filter(r -> r.versions.stream().anyMatch(v -> v.referenceIds.contains(ref.id))).map(r -> r.code).toList());
            return m;
        }).toList();
    }

    private LegalReference checkReference(ReferenceInput in) {
        if (in == null || !("law".equals(in.kind()) || "external".equals(in.kind()))) throw error(HttpStatus.BAD_REQUEST, "ข้อมูลแหล่งอ้างอิงไม่ครบถ้วน");
        boolean law = "law".equals(in.kind());
        if (law ? blank(in.lawId()) : in.url() == null || !URL.matcher(in.url().trim()).find()) throw error(HttpStatus.BAD_REQUEST, "ข้อมูลแหล่งอ้างอิงไม่ครบถ้วน");
        if (blank(in.title())) throw error(HttpStatus.BAD_REQUEST, "กรุณาระบุชื่อแหล่งอ้างอิง");
        LegalReference ref = new LegalReference();
        ref.kind = in.kind(); ref.title = in.title().trim();
        ref.section = in.section() == null ? "" : in.section().trim();
        if (law && !requirements.lawExists(in.lawId().trim())) throw error(HttpStatus.BAD_REQUEST, "ไม่พบกฎหมายนี้ในระบบคลังกฎหมายและมาตรฐาน");
        if (law) ref.lawId = in.lawId().trim(); else ref.url = in.url().trim();
        return ref;
    }
    public Map<String, Object> createReference(ReferenceInput in) {
        LegalReference ref = checkReference(in);
        ref.id = "REF-" + sequences.next("plant.reference", () -> requirements.findAllReferences().stream().mapToInt(x -> number(x.id)).max().orElse(0));
        requirements.insertReference(ref);
        return Map.of("id", ref.id);
    }
    public Map<String, Object> updateReference(String id, ReferenceInput in) {
        if (!requirements.referenceExists(id)) throw error(HttpStatus.NOT_FOUND, "ไม่พบแหล่งอ้างอิงที่ต้องการแก้ไข");
        LegalReference ref = checkReference(in);
        ref.id = id;
        requirements.saveReference(ref);
        return Map.of("id", id);
    }

    /** Digits of an id such as R12, PR-012 or REF-3 (0 when none). */
    private static int number(String s) {
        String digits = s == null ? "" : s.replaceAll("\\D", "");
        return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    }
}
