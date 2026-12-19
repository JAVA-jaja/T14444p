package th.ac.ipm.auth.plantcheck.service;

import th.ac.ipm.auth.platform.PlantDirectory;
import static th.ac.ipm.auth.plantcheck.service.RequirementRules.blank;
import static th.ac.ipm.auth.plantcheck.service.RequirementRules.effectiveVersion;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.plantcheck.db.CheckRecord;
import th.ac.ipm.auth.plantcheck.db.CheckResult;
import th.ac.ipm.auth.plantcheck.db.RequirementResult;
import th.ac.ipm.auth.plantcheck.model.Applicability;
import th.ac.ipm.auth.plantcheck.model.LegalReference;
import th.ac.ipm.auth.plantcheck.model.Requirement;
import th.ac.ipm.auth.plantcheck.model.RequirementVersion;
import th.ac.ipm.auth.plantcheck.model.SavedCheck;

/** Farmer side (U2–U6): match requirements, build the result, save it, read the farmer's own history. */
@Service
public class CheckService {
    public static final String VARIETY_UNKNOWN = "unknown";
    private static final String UNKNOWN_NAME = "ไม่ทราบพันธุ์";
    private static final Map<String, Integer> RANK = Map.of("required", 3, "conditional", 2, "not_required", 1);
    private static final Map<String, String> OVERALL_TEXT = Map.of("required", "ต้องขออนุญาตก่อนดำเนินกิจกรรม",
            "conditional", "ขึ้นกับเงื่อนไข", "not_required", "ไม่ต้องขออนุญาต ตามข้อกำหนดที่พบ", "none", "ไม่พบข้อกำหนดที่เกี่ยวข้อง");

    public record CheckInput(String plantId, String activity, String varietyId, String countryCode) { }
    /** A matched requirement version (for saving RequirementResult rows). */
    private record Match(Requirement requirement, RequirementVersion version) { }
    private record Evaluation(Map<String, Object> result, List<Match> matches) { }

    private final RuleStore rules;
    private final CheckStore checks;
    private final PlantDirectory plants;
    /** ระบบคลังกฎหมายและมาตรฐาน (read only): wording of the cited sections, version and source of each cited law. null = not available. */
    private final LawReader laws;

    public CheckService(RuleStore rules, CheckStore checks, PlantDirectory plants) { this(rules, checks, plants, null); }

    @Autowired
    public CheckService(RuleStore rules, CheckStore checks, PlantDirectory plants, LawReader laws) {
        this.rules = rules; this.checks = checks; this.plants = plants; this.laws = laws;
    }

    /** The law repository as seen during one check: law states (for change alerts) and each cited law read once. */
    private final class LawView {
        final Map<String, LawReader.LawState> states = laws == null ? Map.of() : laws.states();
        private final Map<String, Optional<LawReader.LawInfo>> read = new LinkedHashMap<>();
        Optional<LawReader.LawInfo> law(String id) { return laws == null || id == null ? Optional.empty() : read.computeIfAbsent(id, laws::law); }
    }

    private static boolean rowMatches(Applicability row, String jurisdiction, String plantId, String activity, String varietyId, String countryCode) {
        return Objects.equals(row.plantId, plantId) && row.activities.contains(activity)
                && (row.varietyIds == null || (varietyId != null && row.varietyIds.contains(varietyId)))
                && ("TH".equals(jurisdiction) || ("export".equals(activity) && row.countries != null && row.countries.contains(countryCode)));
    }

    /** FR4 / U2: do the requirements in use for this plant + activity differ by variety? */
    public boolean needsVariety(String plantId, String activity) {
        return varietyMatters(rules.findAll(), plantId, activity);
    }
    /** Does a requirement for this plant + activity depend on the variety's registration / protection status
     *  (RuleVersion.checksVarietyStatus)? The check page then offers the variety field too (optional). */
    public boolean varietyStatusMatters(String plantId, String activity) {
        return rules.findAll().stream().map(RequirementRules::effectiveVersion).flatMap(Optional::stream)
                .filter(v -> v.checksVarietyStatus)
                .anyMatch(v -> v.applicability.stream().anyMatch(a -> Objects.equals(a.plantId, plantId) && a.activities.contains(activity)));
    }
    private static boolean varietyMatters(List<Requirement> all, String plantId, String activity) {
        return all.stream().map(RequirementRules::effectiveVersion).flatMap(Optional::stream)
                .anyMatch(v -> v.applicability.stream().anyMatch(a -> Objects.equals(a.plantId, plantId) && a.activities.contains(activity) && a.varietyIds != null));
    }

    /** One requirement line of a result (same shape as the frontend demo). */
    private Map<String, Object> item(Requirement r, RequirementVersion v, String countryCode, Map<String, LegalReference> list, LawView lawView) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("requirementId", r.id); item.put("code", r.code); item.put("versionNo", v.no);
        item.put("effectiveFrom", v.effectiveFrom); item.put("publishedAt", v.publishedAt);
        item.put("title", v.title); item.put("jurisdiction", v.jurisdiction);
        item.put("countryName", "DEST".equals(v.jurisdiction) ? plants.countryName(countryCode) : null);
        item.put("permit", v.permit); item.put("conditions", v.conditions);
        item.put("plainSummary", v.plainSummary == null ? "" : v.plainSummary);
        item.put("documents", v.documents.stream().map(d -> Map.<String, Object>of("name", d.name, "note", d.note == null ? "" : d.note,
                "mandatory", d.mandatory, "issuingAgency", d.issuingAgency == null ? "" : d.issuingAgency,
                "formUrl", d.formUrl == null ? "" : d.formUrl)).toList());
        item.put("checksVarietyStatus", v.checksVarietyStatus);
        // where the requirement text comes from and how current it is (shown to the farmer, not only to the Admin)
        item.put("publishedBy", v.publishedBy);
        item.put("lawsReviewedAt", v.lawsReviewedAt);
        item.put("dataAsOf", LawChangeAlerts.later(v.publishedAt, v.lawsReviewedAt));
        item.put("sourceNote", v.note == null ? "" : v.note);
        item.put("lawAlerts", v.referenceCopies == null ? List.of() : LawChangeAlerts.of(v, lawView.states));
        // the references stored with the version (a published version keeps the references it was published with)
        List<LegalReference> refs = v.referenceCopies != null ? v.referenceCopies : v.referenceIds.stream().map(list::get).filter(Objects::nonNull).toList();
        item.put("references", refs.stream().map(ref -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("kind", ref.kind); m.put("title", ref.title); m.put("lawId", ref.lawId); m.put("url", ref.url);
            m.put("section", ref.section == null ? "" : ref.section);
            if ("law".equals(ref.kind)) lawView.law(ref.lawId).ifPresent(law -> addLaw(m, ref, law));
            return m;
        }).toList());
        item.put("terms", terms(item, refs, lawView));
        return item;
    }

    /** Words in this requirement's texts that a cited law defines (its definitions section), with the law's own
     *  meaning. Only terms that appear in the text shown to the farmer, longest first; none are made up. */
    private static List<Map<String, Object>> terms(Map<String, Object> item, List<LegalReference> refs, LawView lawView) {
        StringBuilder shown = new StringBuilder().append(item.get("title")).append('\n').append(item.get("conditions")).append('\n').append(item.get("plainSummary"));
        for (Object o : (List<?>) item.get("documents")) { Map<?, ?> d = (Map<?, ?>) o; shown.append('\n').append(d.get("name")).append(' ').append(d.get("note")); }
        String text = shown.toString();
        List<Map<String, Object>> out = new ArrayList<>();
        Set<String> seenLaws = new HashSet<>();
        for (LegalReference ref : refs) {
            if (!"law".equals(ref.kind) || ref.lawId == null || !seenLaws.add(ref.lawId)) continue;
            lawView.law(ref.lawId).ifPresent(law -> {
                for (LawSections.Definition d : LawSections.definitions(law.content())) {
                    if (!text.contains(d.term())) continue;
                    Map<String, Object> t = new LinkedHashMap<>();
                    t.put("term", d.term()); t.put("meaning", d.meaning()); t.put("lawId", law.code()); t.put("lawName", law.name());
                    t.put("section", d.section() == null ? "" : "มาตรา " + d.section());
                    out.add(t);
                }
            });
        }
        out.sort(Comparator.comparingInt((Map<String, Object> t) -> ((String) t.get("term")).length()).reversed());
        return out;
    }

    /** The cited law as kept in ระบบคลังกฎหมายและมาตรฐาน: its newest version and source, and the wording of the sections
     *  the reference names (only sections found in the stored text). */
    private static void addLaw(Map<String, Object> m, LegalReference ref, LawReader.LawInfo law) {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("name", law.name()); info.put("status", law.status()); info.put("source", law.source()); info.put("sourceUrl", law.sourceUrl());
        info.put("versionNo", law.versionNo()); info.put("publishedOn", law.publishedOn()); info.put("effectiveOn", law.effectiveOn());
        info.put("changeNote", law.changeNote()); info.put("updatedAt", law.updatedAt());
        m.put("law", info);
        String content = law.content();
        List<Map<String, Object>> sections = new ArrayList<>();
        for (String key : LawSections.cited(ref.title + " " + (ref.section == null ? "" : ref.section))) {
            LawSections.text(content, key).ifPresent(text -> {
                Map<String, Object> s = new LinkedHashMap<>();
                s.put("key", key); s.put("label", "มาตรา " + key); s.put("text", text);
                sections.add(s);
            });
        }
        m.put("sections", sections);
    }

    /** All documents once, with the requirement codes that need them. */
    private static List<Map<String, Object>> documents(List<Map<String, Object>> items) {
        List<Map<String, Object>> docs = new ArrayList<>();
        for (Map<String, Object> i : items) {
            for (Object o : (List<?>) i.get("documents")) {
                Map<?, ?> d = (Map<?, ?>) o;
                Optional<Map<String, Object>> same = docs.stream().filter(x -> x.get("name").equals(d.get("name"))).findFirst();
                if (same.isPresent()) {
                    @SuppressWarnings("unchecked") List<String> from = (List<String>) same.get().get("from");
                    from.add((String) i.get("code"));
                    @SuppressWarnings("unchecked") List<Map<String, Object>> uses = (List<Map<String, Object>>) same.get().get("uses");
                    uses.add(use(i, d));
                    if (Boolean.TRUE.equals(d.get("mandatory"))) same.get().put("mandatory", true); // needed by at least one requirement
                } else {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("name", d.get("name")); m.put("note", d.get("note")); m.put("from", new ArrayList<>(List.of((String) i.get("code"))));
                    m.put("mandatory", d.get("mandatory")); m.put("issuingAgency", d.get("issuingAgency")); m.put("formUrl", d.get("formUrl"));
                    m.put("uses", new ArrayList<>(List.of(use(i, d))));
                    docs.add(m);
                }
            }
        }
        return docs;
    }

    /** Which requirement asks for a document and that requirement's note on it (a condition or how to provide it), so the summary keeps
     *  notes such as "เฉพาะการแลกเปลี่ยนเพื่อการค้า" instead of dropping them when the document is listed once. */
    private static Map<String, Object> use(Map<String, Object> item, Map<?, ?> doc) {
        Map<String, Object> u = new LinkedHashMap<>();
        u.put("code", item.get("code")); u.put("note", doc.get("note") == null ? "" : doc.get("note"));
        return u;
    }

    private Map<String, Object> input(String plantId, String activity, String varietyId, boolean varietyUnknown, String countryCode) {
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("plantId", plantId); input.put("plantName", plants.plantName(plantId)); input.put("activity", activity);
        input.put("varietyId", varietyId);
        input.put("varietyName", varietyId != null ? plants.variety(varietyId).map(PlantDirectory.Variety::name).orElse(null) : varietyUnknown ? UNKNOWN_NAME : null);
        input.put("countryCode", countryCode); input.put("countryName", plants.countryName(countryCode));
        return input;
    }

    /** U3–U4: the full result (same shape as the frontend demo). Abnormal paths become 400 or warnings. */
    public Map<String, Object> evaluate(CheckInput in) { return run(in).result(); }

    private Evaluation run(CheckInput in) {
        if (in == null || !plants.plantExists(in.plantId()) || blank(in.activity())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ข้อมูลไม่ครบ กรุณาเลือกชนิดพืชและกิจกรรม");
        }
        if (!RequirementRules.ACTIVITIES.contains(in.activity())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "กิจกรรมไม่ถูกต้อง");
        boolean export = "export".equals(in.activity());
        if (export && blank(in.countryCode())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "กรุณาระบุประเทศปลายทาง");
        if (export && !plants.countryExists(in.countryCode())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ประเทศปลายทางไม่ถูกต้อง");
        String plantId = in.plantId();
        String activity = in.activity();
        String varietyId = blank(in.varietyId()) || VARIETY_UNKNOWN.equals(in.varietyId()) ? null : in.varietyId();
        String countryCode = export ? in.countryCode() : null;
        Optional<PlantDirectory.Variety> variety = varietyId == null ? Optional.empty() : plants.variety(varietyId);

        List<Requirement> all = rules.findAll();
        Map<String, LegalReference> list = new LinkedHashMap<>();
        rules.findAllReferences().forEach(r -> list.put(r.id, r));

        List<Match> matches = new ArrayList<>();
        for (Requirement r : all) {
            Optional<RequirementVersion> ov = effectiveVersion(r);
            if (ov.isEmpty()) continue;
            RequirementVersion v = ov.get();
            if (v.applicability.stream().anyMatch(row -> rowMatches(row, v.jurisdiction, plantId, activity, varietyId, countryCode))) matches.add(new Match(r, v));
        }
        matches.sort(Comparator.<Match>comparingInt(m -> -RANK.get(m.version().permit))
                .thenComparing(m -> m.version().jurisdiction).thenComparing(m -> m.requirement().code));
        LawView lawView = new LawView();
        List<Map<String, Object>> items = matches.stream().map(m -> item(m.requirement(), m.version(), countryCode, list, lawView)).toList();

        String overall = items.isEmpty() ? "none"
                : RANK.keySet().stream().filter(k -> items.stream().anyMatch(i -> k.equals(i.get("permit"))))
                    .max(Comparator.comparingInt(RANK::get)).orElse("none");

        List<String> warnings = new ArrayList<>();
        boolean needsVariety = varietyMatters(all, plantId, activity);
        if (needsVariety && varietyId == null) warnings.add("ข้อกำหนดของพืชและกิจกรรมนี้แตกต่างตามพันธุ์ แต่ไม่ได้ระบุพันธุ์ ผลนี้จึงอาจไม่ครบทุกข้อกำหนด");
        // U2 abnormal path 2: the variety given matches none of the variety-specific requirements
        if (needsVariety && varietyId != null && all.stream().map(RequirementRules::effectiveVersion).flatMap(Optional::stream)
                .noneMatch(v -> v.applicability.stream().anyMatch(a -> Objects.equals(a.plantId, plantId) && a.activities.contains(activity)
                        && a.varietyIds != null && a.varietyIds.contains(varietyId)))) {
            warnings.add("พันธุ์ที่ระบุไม่ตรงกับข้อกำหนดที่แยกตามพันธุ์ ข้อมูลอาจไม่เพียงพอต่อการตรวจสอบ ควรสอบถามหน่วยงานที่เกี่ยวข้องเพิ่มเติม");
        }
        if (export && items.stream().noneMatch(i -> "DEST".equals(i.get("jurisdiction")))) {
            warnings.add("ระบบยังไม่มีข้อมูลข้อกำหนดของประเทศปลายทาง (" + plants.countryName(countryCode) + ") ควรตรวจสอบกับหน่วยงานของประเทศปลายทางเพิ่มเติม");
        }
        Map<String, Object> varietyStatus = null;
        if (items.stream().anyMatch(i -> Boolean.TRUE.equals(i.get("checksVarietyStatus")))) {
            if (variety.isPresent()) {
                varietyStatus = new LinkedHashMap<>();
                varietyStatus.put("varietyId", varietyId); varietyStatus.put("name", variety.get().name());
                varietyStatus.put("registryStatus", variety.get().registryStatus());
                varietyStatus.put("registered", variety.get().registered()); varietyStatus.put("protected", variety.get().isProtected());
            } else if (!plants.hasVarieties(plantId)) {
                warnings.add("มีข้อกำหนดที่ขึ้นกับสถานะการขึ้นทะเบียนหรือการคุ้มครองพันธุ์ แต่ทะเบียนพันธุ์พืชยังไม่มีรายชื่อพันธุ์ของ" + plants.plantName(plantId)
                        + " จึงยังตรวจสถานะของพันธุ์ไม่ได้ ควรตรวจกับกรมวิชาการเกษตรว่าพันธุ์ที่ใช้ได้รับความคุ้มครองหรือไม่");
            } else if (!needsVariety) {
                warnings.add("มีข้อกำหนดที่ขึ้นกับสถานะการขึ้นทะเบียนหรือการคุ้มครองพันธุ์ ระบุพันธุ์เพื่อดูสถานะจากทะเบียนพันธุ์พืช");
            }
        }
        if (items.stream().anyMatch(i -> ((List<?>) i.get("documents")).isEmpty())) warnings.add("ข้อกำหนดบางรายการยังไม่มีข้อมูลเอกสารที่ต้องเตรียมในระบบ");
        if (items.stream().anyMatch(i -> ((List<?>) i.get("references")).isEmpty())) warnings.add("ข้อกำหนดบางรายการยังไม่มีข้อมูลแหล่งอ้างอิงกฎหมายในระบบ");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("checkedAt", RequirementRules.now());
        result.put("input", input(plantId, activity, varietyId, VARIETY_UNKNOWN.equals(in.varietyId()), countryCode));
        result.put("overall", overall); result.put("items", items);
        result.put("documents", documents(items)); result.put("varietyStatus", varietyStatus); result.put("warnings", warnings);
        return new Evaluation(result, matches);
    }

    /** U5: the server checks again from the submitted input and stores that result (never the client's copy). */
    public SavedCheck save(String ownerId, Map<String, Object> submitted) {
        Object in = submitted == null ? null : submitted.get("input");
        if (!(in instanceof Map<?, ?> m) || blank(str(m.get("plantId"))) || blank(str(m.get("activity")))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ข้อมูลผลการตรวจสอบไม่ครบ");
        }
        String variety = str(m.get("varietyId"));
        if (blank(variety) && UNKNOWN_NAME.equals(str(m.get("varietyName")))) variety = VARIETY_UNKNOWN;
        return save(ownerId, new CheckInput(str(m.get("plantId")), str(m.get("activity")), variety, str(m.get("countryCode"))), null);
    }

    /** Evaluates and stores. {@code at} = time of the check and of saving (null = now; the demo data gives its own). */
    public SavedCheck save(String ownerId, CheckInput input, String at) {
        Evaluation e = run(input);
        String time = at != null ? at : RequirementRules.now();
        @SuppressWarnings("unchecked") Map<String, Object> in = (Map<String, Object>) e.result().get("input");

        CheckResult result = new CheckResult();
        result.overallStatus = (String) e.result().get("overall");
        result.summary = OVERALL_TEXT.get(result.overallStatus) + " · พบข้อกำหนด " + e.matches().size() + " รายการ";
        result.generatedAt = time;
        @SuppressWarnings("unchecked") List<String> warnings = (List<String>) e.result().get("warnings");
        result.warnings = warnings;
        @SuppressWarnings("unchecked") Map<String, Object> varietyStatus = (Map<String, Object>) e.result().get("varietyStatus");
        result.varietyStatus = varietyStatus;

        List<RequirementResult> items = e.matches().stream().map(x -> {
            RequirementResult it = new RequirementResult();
            it.ruleVersionId = x.version().uuid; it.status = x.version().permit;
            it.permissionRequired = "required".equals(x.version().permit) ? Boolean.TRUE : "not_required".equals(x.version().permit) ? Boolean.FALSE : null;
            it.explanation = x.version().conditions; it.jurisdictionType = x.version().jurisdiction;
            it.countryId = "DEST".equals(x.version().jurisdiction) ? plants.countryId((String) in.get("countryCode")) : null;
            return it;
        }).toList();

        CheckRecord record = new CheckRecord();
        record.userId = ownerId; record.plantId = (String) in.get("plantId"); record.activityType = (String) in.get("activity");
        record.destinationCountryId = plants.countryId((String) in.get("countryCode")); // Country.CountryId
        record.varietyId = in.get("varietyId") != null ? (String) in.get("varietyId") : UNKNOWN_NAME.equals(in.get("varietyName")) ? VARIETY_UNKNOWN : null;
        record.checkedAt = time; record.savedAt = time;

        return toSaved(checks.save(new CheckStore.Stored(record, result, new ArrayList<>(items))), versionIndex(), new LawView());
    }

    /** U6: only the signed-in farmer's own records, newest first. */
    public List<SavedCheck> mine(String ownerId) {
        Map<String, Match> index = versionIndex();
        LawView lawView = new LawView();
        return checks.findByUser(ownerId).stream().map(s -> toSaved(s, index, lawView)).toList();
    }

    public SavedCheck mine(String ownerId, String id) {
        return checks.find(id, ownerId).map(s -> toSaved(s, versionIndex(), new LawView()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ไม่พบผลการตรวจสอบนี้ในประวัติของคุณ"));
    }

    private Map<String, Match> versionIndex() {
        Map<String, Match> index = new LinkedHashMap<>();
        for (Requirement r : rules.findAll()) for (RequirementVersion v : r.versions) index.put(v.uuid, new Match(r, v));
        return index;
    }

    /** A stored check back to the shape the web page shows (the rule versions it used are published, so they never change). */
    private SavedCheck toSaved(CheckStore.Stored s, Map<String, Match> index, LawView lawView) {
        CheckRecord rec = s.record();
        String variety = VARIETY_UNKNOWN.equals(rec.varietyId) ? null : rec.varietyId;
        List<Map<String, Object>> items = s.items().stream().map(it -> index.get(it.ruleVersionId)).filter(Objects::nonNull)
                .map(x -> item(x.requirement(), x.version(), plants.countryCode(rec.destinationCountryId), Map.of(), lawView)).toList();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("checkedAt", rec.checkedAt);
        Map<String, Object> input = input(rec.plantId, rec.activityType, variety, VARIETY_UNKNOWN.equals(rec.varietyId), plants.countryCode(rec.destinationCountryId));
        // the variety's name as it was when checked: the registry may have renamed or removed it since
        if (variety != null && s.result() != null && s.result().varietyStatus != null && s.result().varietyStatus.get("name") != null) {
            input.put("varietyName", s.result().varietyStatus.get("name"));
        }
        result.put("input", input);
        result.put("overall", s.result() == null ? "none" : s.result().overallStatus);
        result.put("items", items); result.put("documents", documents(items));
        result.put("varietyStatus", s.result() == null ? null : s.result().varietyStatus);
        result.put("warnings", s.result() == null || s.result().warnings == null ? List.of() : s.result().warnings);
        SavedCheck out = new SavedCheck();
        out.id = rec.id; out.ownerId = rec.userId; out.savedAt = rec.savedAt; out.result = result;
        return out;
    }

    private static String str(Object o) { return o == null ? null : o.toString(); }
}
