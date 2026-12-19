package th.ac.ipm.auth.lawrepo.service;

import static th.ac.ipm.auth.lawrepo.service.LawRules.blank;
import static th.ac.ipm.auth.lawrepo.service.LawRules.cut;
import static th.ac.ipm.auth.lawrepo.service.LawRules.now;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.lawrepo.model.EditRecord;
import th.ac.ipm.auth.lawrepo.model.Law;
import th.ac.ipm.auth.lawrepo.model.LawSummary;
import th.ac.ipm.auth.lawrepo.model.LawVersion;
import th.ac.ipm.auth.lawrepo.model.PlantLink;
import th.ac.ipm.auth.lawrepo.model.Topic;
import th.ac.ipm.auth.lawrepo.model.Verification;
import th.ac.ipm.auth.lawrepo.store.EditTable;
import th.ac.ipm.auth.lawrepo.store.LawTable;
import th.ac.ipm.auth.lawrepo.store.SummaryTable;
import th.ac.ipm.auth.lawrepo.store.TopicTable;
import th.ac.ipm.auth.lawrepo.store.VerificationTable;
import th.ac.ipm.auth.platform.PlantDirectory;
import th.ac.ipm.auth.platform.Sequences;

/** ระบบคลังกฎหมายและมาตรฐาน: law data (3.1), versions (3.2), edit history (3.3, written here on every change),
 *  topics and plant links (3.8), verification (3.6). Same behaviour as the frontend demo (mocks/mockServer.js). */
@Service
public class LawService {
    public record LawInput(String name, String type, String status, String source, String sourceUrl, String description) { }
    public record VersionInput(String publishedOn, String effectiveOn, String content, String changeNote) { }
    public record VerificationInput(String lawId, String target, Integer versionNo, String result, String note) { }

    private final LawTable laws;
    private final TopicTable topics;
    private final SummaryTable summaries;
    private final VerificationTable verifications;
    private final EditTable edits;
    private final PlantDirectory plants;
    private final Sequences sequences;

    public LawService(LawTable laws, TopicTable topics, SummaryTable summaries, VerificationTable verifications,
                      EditTable edits, PlantDirectory plants, Sequences sequences) {
        this.laws = laws; this.topics = topics; this.summaries = summaries; this.verifications = verifications;
        this.edits = edits; this.plants = plants; this.sequences = sequences;
    }

    static ResponseStatusException error(HttpStatus status, String message) { return new ResponseStatusException(status, message); }

    Law mustGet(String id) { return laws.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "ไม่พบกฎหมาย " + id)); }
    private static LawVersion mustVersion(Law l, int no) {
        return l.versions.stream().filter(v -> v.no == no).findFirst().orElseThrow(() -> error(HttpStatus.NOT_FOUND, "ไม่พบฉบับที่ " + no + " ของกฎหมายนี้"));
    }
    static LawVersion current(Law l) { return l.versions.stream().max(Comparator.comparingInt(v -> v.no)).orElseThrow(); }
    private String topicName(String id) { return topics.findById(id).map(t -> t.name).orElse(id); }

    /** Makes an edit record and marks the law as updated (so its verification shows "รอตรวจสอบ"). It is written by {@link #store}. */
    private EditRecord logEdit(Law law, Integer versionNo, String type, String detail, String before, String after, String user) {
        EditRecord e = new EditRecord();
        e.id = "E" + sequences.next("law.edit", () -> edits.findAll().stream().mapToInt(x -> Sequences.number(x.id)).max().orElse(0));
        e.lawId = law.id; e.versionNo = versionNo; e.editedBy = user; e.editedAt = now();
        e.type = type; e.detail = detail; e.before = before; e.after = after;
        law.updatedAt = e.editedAt;
        return e;
    }

    /** Writes the law first (409 on a concurrent change), then its edit record, which points to the law and version rows. */
    private void store(Law l, EditRecord e) {
        if (l.createdAt == null) { l.createdAt = e.editedAt; l.createdBy = e.editedBy; }
        laws.save(l);
        String version = e.versionNo == null ? null : l.versions.stream().filter(v -> v.no == e.versionNo).findFirst().map(v -> v.uuid).orElse(null);
        edits.save(e, l.uuid, version);
    }

    /* ---------------- read ---------------- */
    public List<Law> listLaws() {
        List<Law> all = laws.findAll();
        all.sort(Comparator.comparingInt(l -> Sequences.number(l.id)));
        all.forEach(l -> l.plants.forEach(p -> p.plantName = plants.plantName(p.plantId)));
        return all;
    }
    public List<Topic> listTopics() {
        List<Topic> all = topics.findAll();
        all.sort(Comparator.comparingInt(t -> Sequences.number(t.id)));
        return all;
    }
    public List<LawSummary> listSummaries() { return summaries.findAll(); }
    public List<Verification> listVerifications() { return verifications.findAll(); }
    public List<EditRecord> listEdits() { return edits.findAll(); }

    /* ---------------- law main data (3.1) ---------------- */
    private static void checkLaw(LawInput in) {
        if (in == null || blank(in.name())) throw error(HttpStatus.BAD_REQUEST, "กรุณากรอกชื่อกฎหมาย");
        if (!LawRules.TYPES.contains(in.type())) throw error(HttpStatus.BAD_REQUEST, "กรุณาเลือกประเภทกฎหมาย");
        if (!LawRules.STATUSES.contains(in.status())) throw error(HttpStatus.BAD_REQUEST, "กรุณาเลือกสถานะทางกฎหมาย");
        if (blank(in.source())) throw error(HttpStatus.BAD_REQUEST, "กรุณาระบุแหล่งที่มา");
        if (!blank(in.sourceUrl()) && !LawRules.URL.matcher(in.sourceUrl().trim()).find()) throw error(HttpStatus.BAD_REQUEST, "รูปแบบลิงก์ไม่ถูกต้อง ต้องขึ้นต้นด้วย http:// หรือ https://");
    }

    public Map<String, Object> createLaw(LawInput in, String user) {
        checkLaw(in);
        Law l = new Law();
        l.id = "L" + sequences.next("law.law", () -> laws.findAll().stream().mapToInt(x -> Sequences.number(x.id)).max().orElse(0));
        l.name = in.name().trim(); l.type = in.type(); l.status = in.status(); l.source = in.source().trim();
        l.sourceUrl = blank(in.sourceUrl()) ? "" : in.sourceUrl().trim();
        l.description = in.description() == null ? "" : in.description().trim();
        LawVersion v = new LawVersion();
        v.no = 1; v.publishedOn = ""; v.effectiveOn = ""; v.previousNo = null; // not known yet: entered with the full text
        v.changeNote = "ฉบับแรก (ยังไม่มีเนื้อหา)"; v.content = "(ยังไม่ได้บันทึกเนื้อหากฎหมายฉบับเต็ม)"; v.updatedAt = now();
        l.versions.add(v);
        EditRecord edit = logEdit(l, 1, "เพิ่มกฎหมาย", "เพิ่ม " + l.name, "–", "เพิ่มข้อมูลหลัก", user);
        store(l, edit);
        return Map.of("id", l.id);
    }

    public Map<String, Object> updateLaw(String id, LawInput in, String user) {
        Law l = mustGet(id);
        checkLaw(in);
        List<String> changed = new ArrayList<>();
        if (!Objects.equals(l.name, in.name().trim())) changed.add("ชื่อ");
        if (!Objects.equals(l.type, in.type())) changed.add("ประเภท");
        if (!Objects.equals(l.status, in.status())) changed.add("สถานะ");
        if (!Objects.equals(l.source, in.source().trim())) changed.add("แหล่งที่มา");
        l.name = in.name().trim(); l.type = in.type(); l.status = in.status(); l.source = in.source().trim();
        if (!blank(in.sourceUrl())) l.sourceUrl = in.sourceUrl().trim();
        l.description = in.description() == null ? "" : in.description().trim();
        EditRecord edit = logEdit(l, null, "แก้ไขข้อมูลหลัก", changed.isEmpty() ? "แก้ไขรายละเอียด" : "แก้ไข " + String.join(", ", changed), "ข้อมูลเดิม", "ข้อมูลที่บันทึกใหม่", user);
        store(l, edit);
        return Map.of("id", id);
    }

    /* ---------------- versions (3.2) ---------------- */
    private static void checkVersion(VersionInput in, boolean needNote) {
        if (in == null || blank(in.publishedOn()) || !LawRules.DATE.matcher(in.publishedOn()).matches()) throw error(HttpStatus.BAD_REQUEST, "กรุณาระบุวันที่ประกาศ");
        if (blank(in.effectiveOn()) || !LawRules.DATE.matcher(in.effectiveOn()).matches()) throw error(HttpStatus.BAD_REQUEST, "กรุณาระบุวันที่มีผลใช้บังคับ");
        if (in.effectiveOn().compareTo(in.publishedOn()) < 0) throw error(HttpStatus.BAD_REQUEST, "วันที่มีผลใช้บังคับต้องไม่ก่อนวันที่ประกาศ");
        if (blank(in.content())) throw error(HttpStatus.BAD_REQUEST, "กรุณากรอกเนื้อหากฎหมาย");
        if (needNote && blank(in.changeNote())) throw error(HttpStatus.BAD_REQUEST, "กรุณาระบุสิ่งที่เปลี่ยนหรือแก้ไข");
    }

    /** Save the full text and dates of a version. */
    public void saveVersionContent(String id, int no, VersionInput in, String user) {
        Law l = mustGet(id);
        LawVersion v = mustVersion(l, no);
        checkVersion(in, false);
        String before = cut(v.content, 80);
        v.publishedOn = in.publishedOn(); v.effectiveOn = in.effectiveOn(); v.content = in.content().trim(); v.updatedAt = now();
        EditRecord edit = logEdit(l, no, "แก้ไขเนื้อหา", "บันทึกเนื้อหาฉบับเต็มและวันที่", before, cut(v.content, 80), user);
        store(l, edit);
    }

    /** Minor edit of an existing version (same version number, recorded in the edit history). */
    public void editVersionMinor(String id, int no, VersionInput in, String user) {
        Law l = mustGet(id);
        LawVersion v = mustVersion(l, no);
        checkVersion(in, true);
        v.publishedOn = in.publishedOn(); v.effectiveOn = in.effectiveOn(); v.content = in.content().trim(); v.updatedAt = now();
        EditRecord edit = logEdit(l, no, "แก้ไขเล็กน้อย", in.changeNote().trim(), "เนื้อหาก่อนแก้ไข", "เนื้อหาหลังแก้ไข", user);
        store(l, edit);
    }

    /** New version when important provisions change, linked to the previous (current) version. */
    public Map<String, Object> createVersion(String id, VersionInput in, String user) { return newVersion(id, in, null, user); }

    /* ---------------- import from an outside source (service/LawImportService) ---------------- */

    /** Law with the dates and full text of version 1 from an outside source, saved in one step with one edit record.
     *  It has no verification yet, so it waits in the verifiers' worklist like any new law. */
    public Map<String, Object> importLaw(LawInput in, VersionInput version, String detail, String user) {
        checkLaw(in);
        checkVersion(version, true);
        String name = in.name().trim();
        laws.findAll().stream().filter(x -> name.equals(x.name)).findFirst()
                .ifPresent(x -> { throw error(HttpStatus.CONFLICT, "มีกฎหมายชื่อนี้ในคลังแล้ว (" + x.id + ") เลือกนำเข้าเป็นเวอร์ชันใหม่ของกฎหมายนั้นแทน"); });
        Law l = new Law();
        l.id = "L" + sequences.next("law.law", () -> laws.findAll().stream().mapToInt(x -> Sequences.number(x.id)).max().orElse(0));
        l.name = name; l.type = in.type(); l.status = in.status(); l.source = in.source().trim();
        l.sourceUrl = blank(in.sourceUrl()) ? "" : in.sourceUrl().trim();
        l.description = in.description() == null ? "" : in.description().trim();
        LawVersion v = new LawVersion();
        v.no = 1; v.publishedOn = version.publishedOn(); v.effectiveOn = version.effectiveOn(); v.previousNo = null;
        v.changeNote = version.changeNote().trim(); v.content = version.content().trim(); v.updatedAt = now();
        l.versions.add(v);
        EditRecord edit = logEdit(l, 1, "เพิ่มกฎหมาย", detail, "–", "ข้อมูลหลักและเนื้อหาฉบับที่ 1 (" + v.content.length() + " ตัวอักษร)", user);
        store(l, edit);
        return Map.of("id", l.id, "no", 1);
    }

    /** Full text from an outside source saved as a new version of an existing law; the source link moves to the new version. */
    public Map<String, Object> importVersion(String id, VersionInput in, String sourceUrl, String user) { return newVersion(id, in, sourceUrl, user); }

    private Map<String, Object> newVersion(String id, VersionInput in, String sourceUrl, String user) {
        Law l = mustGet(id);
        checkVersion(in, true);
        if (!blank(sourceUrl)) l.sourceUrl = sourceUrl.trim();
        LawVersion cur = current(l);
        LawVersion v = new LawVersion();
        v.no = cur.no + 1; v.publishedOn = in.publishedOn(); v.effectiveOn = in.effectiveOn(); v.previousNo = cur.no;
        v.changeNote = in.changeNote().trim(); v.content = in.content().trim(); v.updatedAt = now();
        l.versions.add(v);
        EditRecord edit = logEdit(l, v.no, "สร้างเวอร์ชันใหม่", "สร้างฉบับที่ " + v.no + " ต่อจากฉบับที่ " + cur.no + ": " + v.changeNote,
                "ฉบับที่ " + cur.no + " เป็นฉบับปัจจุบัน", "ฉบับที่ " + v.no + " เป็นฉบับปัจจุบัน", user);
        store(l, edit);
        return Map.of("id", l.id, "no", v.no);
    }

    /* ---------------- topics (3.8) ---------------- */
    public Map<String, Object> createTopic(String name) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) throw error(HttpStatus.BAD_REQUEST, "กรุณากรอกชื่อหัวข้อ");
        if (topics.findAll().stream().anyMatch(t -> t.name.equals(n))) throw error(HttpStatus.CONFLICT, "มีหัวข้อชื่อนี้แล้ว");
        Topic t = new Topic("T" + sequences.next("law.topic", () -> topics.findAll().stream().mapToInt(x -> Sequences.number(x.id)).max().orElse(0)), n);
        topics.save(t);
        return Map.of("id", t.id);
    }
    public void renameTopic(String topicId, String name) {
        Topic t = topics.findById(topicId).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "ไม่พบหัวข้อนี้"));
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) throw error(HttpStatus.BAD_REQUEST, "กรุณากรอกชื่อหัวข้อ");
        if (topics.findAll().stream().anyMatch(x -> x.name.equals(n) && !x.id.equals(topicId))) throw error(HttpStatus.CONFLICT, "มีหัวข้อชื่อนี้แล้ว");
        t.name = n;
        topics.save(t);
    }
    public void linkTopic(String lawId, String topicId, String user) {
        Law l = mustGet(lawId);
        if (topicId == null || !topics.existsById(topicId)) throw error(HttpStatus.NOT_FOUND, "ไม่พบหัวข้อนี้");
        if (!l.topicIds.contains(topicId)) l.topicIds.add(topicId);
        String n = topicName(topicId);
        EditRecord edit = logEdit(l, null, "แก้ไขข้อมูลหลัก", "เชื่อมโยงกับหัวข้อ “" + n + "”", "–", n, user);
        store(l, edit);
    }
    public void unlinkTopic(String lawId, String topicId, String user) {
        Law l = mustGet(lawId);
        l.topicIds.remove(topicId);
        String n = topicName(topicId);
        EditRecord edit = logEdit(l, null, "แก้ไขข้อมูลหลัก", "นำออกจากหัวข้อ “" + n + "”", "หัวข้อรวม “" + n + "”", "ไม่มีหัวข้อ “" + n + "”", user);
        store(l, edit);
    }

    /* ---------------- plant links by plantId (3.8) ---------------- */
    public void linkPlant(String lawId, String plantId, String relation, String user) {
        String id = plantId == null ? "" : plantId.trim().toUpperCase();
        if (!plants.plantExists(id)) throw error(HttpStatus.BAD_REQUEST, "ไม่พบ plantId นี้ในทะเบียนพืช");
        if (!LawRules.PLANT_RELATIONS.contains(relation)) throw error(HttpStatus.BAD_REQUEST, "กรุณาเลือกความสัมพันธ์ระหว่างกฎหมายกับพืช");
        Law l = mustGet(lawId);
        if (l.plants.stream().anyMatch(x -> x.plantId.equals(id))) throw error(HttpStatus.CONFLICT, "plantId นี้เชื่อมโยงกับกฎหมายนี้อยู่แล้ว");
        l.plants.add(new PlantLink(id, relation));
        EditRecord edit = logEdit(l, null, "เชื่อมโยงพืช", "เพิ่มการเชื่อมโยง plantId " + id, "–", id + " · " + relation, user);
        store(l, edit);
    }
    public void unlinkPlant(String lawId, String plantId, String user) {
        Law l = mustGet(lawId);
        l.plants.removeIf(x -> x.plantId.equals(plantId));
        EditRecord edit = logEdit(l, null, "เชื่อมโยงพืช", "ยกเลิกการเชื่อมโยง " + plantId, plantId, "–", user);
        store(l, edit);
    }

    /* ---------------- summary (FR6 · แก้ไขสรุปกฎหมาย) ---------------- */
    public record SummaryInput(List<LawSummary.Section> sections) { }

    /** Save the plain-language summary of a version. It goes back to "รอตรวจสอบ" until a verifier checks it again. */
    public void saveSummary(String id, int no, SummaryInput in, String user) {
        Law l = mustGet(id);
        mustVersion(l, no);
        List<LawSummary.Section> sections = in == null || in.sections() == null ? List.of() : in.sections();
        if (sections.isEmpty()) throw error(HttpStatus.BAD_REQUEST, "สรุปต้องมีอย่างน้อย 1 หัวข้อ");
        java.util.Set<String> titles = new java.util.HashSet<>();
        List<LawSummary.Section> clean = new java.util.ArrayList<>();
        for (LawSummary.Section x : sections) {
            if (x == null || blank(x.title()) || blank(x.body())) throw error(HttpStatus.BAD_REQUEST, "กรุณากรอกชื่อหัวข้อและเนื้อหาของทุกหัวข้อ");
            if (!titles.add(x.title().trim())) throw error(HttpStatus.BAD_REQUEST, "ชื่อหัวข้อ “" + x.title().trim() + "” ซ้ำกัน");
            clean.add(new LawSummary.Section(x.title().trim(), x.body().trim()));
        }
        LawSummary old = summaries.findAll().stream().filter(s -> s.lawId.equals(l.id) && s.versionNo == no).findFirst().orElse(null);
        LawSummary s = new LawSummary();
        s.lawId = l.id; s.versionNo = no; s.sections = clean; s.updatedAt = now();
        EditRecord edit = logEdit(l, no, "แก้ไขสรุป", (old == null ? "เพิ่มสรุป " : "แก้ไขสรุป ") + clean.size() + " หัวข้อ",
                old == null ? "–" : old.sections.size() + " หัวข้อ", clean.size() + " หัวข้อ", user);
        store(l, edit);
        summaries.save(s, user);
    }

    /* ---------------- verification (3.6) ---------------- */
    public void recordVerification(VerificationInput in, String user) {
        if (in == null || !LawRules.TARGETS.contains(in.target())) throw error(HttpStatus.BAD_REQUEST, "กรุณาเลือกสิ่งที่ตรวจสอบ");
        if (!LawRules.RESULTS.contains(in.result())) throw error(HttpStatus.BAD_REQUEST, "กรุณาเลือกผลการตรวจสอบ");
        String note = in.note() == null ? "" : in.note().trim();
        if ("fail".equals(in.result()) && note.length() < 5) throw error(HttpStatus.BAD_REQUEST, "กรุณาระบุสิ่งที่ต้องแก้ไข (อย่างน้อย 5 ตัวอักษร)");
        Law l = mustGet(in.lawId());
        boolean main = "main".equals(in.target());
        if (!main) {
            if (in.versionNo() == null) throw error(HttpStatus.BAD_REQUEST, "กรุณาเลือกเวอร์ชัน");
            mustVersion(l, in.versionNo());
            if ("summary".equals(in.target()) && summaries.findAll().stream().noneMatch(s -> s.lawId.equals(l.id) && s.versionNo == in.versionNo())) {
                throw error(HttpStatus.NOT_FOUND, "ไม่พบสรุปของเวอร์ชันนี้");
            }
        }
        Verification v = new Verification();
        v.id = "V" + sequences.next("law.verification", () -> verifications.findAll().stream().mapToInt(x -> Sequences.number(x.id)).max().orElse(0));
        v.lawId = l.id; v.target = in.target(); v.versionNo = main ? null : in.versionNo(); v.result = in.result(); v.note = note;
        v.verifiedBy = user; v.verifiedAt = now();
        verifications.save(v);
    }
}
