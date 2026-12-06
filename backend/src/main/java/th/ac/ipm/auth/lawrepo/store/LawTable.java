package th.ac.ipm.auth.lawrepo.store;

import static org.springframework.data.mongodb.core.query.Criteria.where;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.lawrepo.db.LawPlant;
import th.ac.ipm.auth.lawrepo.db.LawRecord;
import th.ac.ipm.auth.lawrepo.db.LawTopic;
import th.ac.ipm.auth.lawrepo.db.LawVersionRecord;
import th.ac.ipm.auth.lawrepo.db.TopicRecord;
import th.ac.ipm.auth.lawrepo.model.Law;
import th.ac.ipm.auth.lawrepo.model.LawVersion;
import th.ac.ipm.auth.lawrepo.model.PlantLink;
import th.ac.ipm.auth.platform.Sequences;

/** Laws in tables Law · LawVersion · LawTopic · LawPlant. The Law row is written first: its version number makes a
 *  concurrent save fail (409) before any other table is touched (MongoDB here has no multi-collection transactions). */
@Component
public class LawTable {
    /** Where a LawVersion row belongs: law code + version number. */
    public record VersionRef(String lawCode, int no) { }

    private final MongoTemplate mongo;

    public LawTable(MongoTemplate mongo) { this.mongo = mongo; }

    static String uuid() { return UUID.randomUUID().toString(); }
    static String lawCode(int no) { return "L" + no; }

    /* ---------------- read ---------------- */
    public long count() { return mongo.count(new Query(), LawRecord.class); }
    public List<Law> findAll() { return assemble(mongo.findAll(LawRecord.class)); }
    public Optional<Law> findById(String code) {
        LawRecord r = byCode(code);
        return r == null ? Optional.empty() : Optional.of(assemble(List.of(r)).get(0));
    }
    private LawRecord byCode(String code) {
        int no = Sequences.number(code);
        if (code == null || !code.equals(lawCode(no))) return null;
        return mongo.findOne(Query.query(where("lawNo").is(no)), LawRecord.class);
    }

    private List<Law> assemble(List<LawRecord> rows) {
        if (rows.isEmpty()) return new ArrayList<>();
        List<String> ids = rows.stream().map(r -> r.id).toList();
        Map<String, List<LawVersionRecord>> versions = mongo.find(Query.query(where("lawId").in(ids)), LawVersionRecord.class).stream()
                .collect(Collectors.groupingBy(v -> v.lawId));
        Map<String, List<LawTopic>> topics = mongo.find(Query.query(where("lawId").in(ids)), LawTopic.class).stream().collect(Collectors.groupingBy(t -> t.lawId));
        Map<String, List<LawPlant>> plants = mongo.find(Query.query(where("lawId").in(ids)), LawPlant.class).stream().collect(Collectors.groupingBy(p -> p.lawId));
        Map<String, TopicRecord> topicRows = mongo.findAll(TopicRecord.class).stream().collect(Collectors.toMap(t -> t.id, Function.identity()));

        List<Law> out = new ArrayList<>();
        for (LawRecord r : rows) {
            Law l = new Law();
            l.uuid = r.id; l.rev = r.rev; l.id = lawCode(r.lawNo); l.name = r.lawName; l.type = r.lawType; l.status = r.status;
            l.source = r.source; l.description = r.description; l.createdBy = r.createdBy; l.createdAt = r.createdAt; l.updatedAt = r.updatedAt;
            List<LawVersionRecord> vs = versions.getOrDefault(r.id, List.of()).stream().sorted(Comparator.comparingInt(v -> Sequences.number(v.versionNumber))).toList();
            Map<String, Integer> noOf = vs.stream().collect(Collectors.toMap(v -> v.id, v -> Sequences.number(v.versionNumber)));
            for (LawVersionRecord vr : vs) {
                LawVersion v = new LawVersion();
                v.uuid = vr.id; v.no = Sequences.number(vr.versionNumber); v.publishedOn = vr.publishedDate; v.effectiveOn = vr.effectiveDate;
                v.previousNo = vr.previousVersionId == null ? null : noOf.get(vr.previousVersionId);
                v.changeNote = vr.changeNote; v.content = vr.fullText; v.updatedAt = vr.updatedAt;
                l.versions.add(v);
                if ("Current".equals(vr.versionStatus)) l.sourceUrl = vr.sourceUrl;
            }
            if (l.sourceUrl == null && !vs.isEmpty()) l.sourceUrl = vs.get(vs.size() - 1).sourceUrl;
            l.topicIds = topics.getOrDefault(r.id, List.of()).stream().map(t -> topicRows.get(t.topicId)).filter(t -> t != null)
                    .sorted(Comparator.comparingInt(t -> t.topicNo)).map(t -> "T" + t.topicNo).collect(Collectors.toCollection(ArrayList::new));
            l.plants = plants.getOrDefault(r.id, List.of()).stream().sorted(Comparator.comparingInt(p -> p.sortOrder))
                    .map(p -> new PlantLink(p.plantId, p.relation)).collect(Collectors.toCollection(ArrayList::new));
            out.add(l);
        }
        return out;
    }

    /** What ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม needs to notice that a cited law changed: its status (and when the law row
     *  last changed) and its newest version (number, when it was added to the repository, when it takes effect). */
    public record LawState(String code, String name, String status, String updatedAt, int latestNo, String latestAddedAt, String latestEffectiveOn,
                           String latestUpdatedAt) { }
    /** Law code (L1) → state. */
    public Map<String, LawState> states() {
        Map<String, LawVersionRecord> newest = new LinkedHashMap<>();
        for (LawVersionRecord v : mongo.findAll(LawVersionRecord.class)) {
            LawVersionRecord cur = newest.get(v.lawId);
            if (cur == null || Sequences.number(v.versionNumber) > Sequences.number(cur.versionNumber)) newest.put(v.lawId, v);
        }
        Map<String, LawState> out = new LinkedHashMap<>();
        for (LawRecord r : mongo.findAll(LawRecord.class)) {
            LawVersionRecord v = newest.get(r.id);
            out.put(lawCode(r.lawNo), new LawState(lawCode(r.lawNo), r.lawName, r.status, r.updatedAt,
                    v == null ? 0 : Sequences.number(v.versionNumber), v == null ? null : v.createdAt, v == null ? null : v.effectiveDate,
                    v == null ? null : v.updatedAt));
        }
        return out;
    }

    /** LawVersion row id → law code + version number (for summaries, verifications and edit history). */
    public Map<String, VersionRef> versionIndex() {
        Map<String, String> codes = mongo.findAll(LawRecord.class).stream().collect(Collectors.toMap(r -> r.id, r -> lawCode(r.lawNo)));
        Map<String, VersionRef> out = new LinkedHashMap<>();
        for (LawVersionRecord v : mongo.findAll(LawVersionRecord.class)) out.put(v.id, new VersionRef(codes.get(v.lawId), Sequences.number(v.versionNumber)));
        return out;
    }
    /** Law row id → law code. */
    public Map<String, String> lawCodes() {
        return mongo.findAll(LawRecord.class).stream().collect(Collectors.toMap(r -> r.id, r -> lawCode(r.lawNo)));
    }
    public String lawUuid(String code) { LawRecord r = byCode(code); return r == null ? null : r.id; }
    /** Law.law_Id → display code (L1). A stored value that is already a code (rows written before) is returned as is. */
    public String lawCode(String lawUuid) {
        if (lawUuid == null) return null;
        if (lawUuid.matches("L\\d+")) return lawUuid;
        LawRecord r = mongo.findById(lawUuid, LawRecord.class);
        return r == null ? null : lawCode(r.lawNo);
    }
    public String versionUuid(String lawUuid, Integer no) {
        if (lawUuid == null || no == null) return null;
        LawVersionRecord v = mongo.findOne(Query.query(where("lawId").is(lawUuid).and("versionNumber").is(String.valueOf(no))), LawVersionRecord.class);
        return v == null ? null : v.id;
    }

    /* ---------------- write ---------------- */
    /** Gives a new law and its new versions their row ids (before the edit history that points to them is written). */
    public void assignIds(Law l) {
        if (l.uuid == null) l.uuid = uuid();
        l.versions.forEach(v -> { if (v.uuid == null) v.uuid = uuid(); });
    }
    public Law insert(Law l) { return save(l); }
    public void saveAll(List<Law> all) { all.forEach(this::save); }

    public Law save(Law l) {
        assignIds(l);
        LawRecord r = new LawRecord();
        r.id = l.uuid; r.rev = l.rev; r.lawNo = Sequences.number(l.id); r.lawName = l.name; r.lawType = l.type; r.status = l.status;
        r.source = l.source; r.description = l.description; r.createdBy = l.createdBy; r.createdAt = l.createdAt; r.updatedAt = l.updatedAt;
        l.rev = mongo.save(r).rev; // fails with OptimisticLockingFailureException → 409

        Map<String, LawVersionRecord> stored = mongo.find(Query.query(where("lawId").is(l.uuid)), LawVersionRecord.class).stream()
                .collect(Collectors.toMap(v -> v.id, Function.identity()));
        int current = l.versions.stream().mapToInt(v -> v.no).max().orElse(0);
        Map<Integer, String> idOf = l.versions.stream().collect(Collectors.toMap(v -> v.no, v -> v.uuid));
        for (LawVersion v : l.versions) {
            LawVersionRecord old = stored.get(v.uuid);
            LawVersionRecord vr = new LawVersionRecord();
            vr.id = v.uuid; vr.lawId = l.uuid; vr.versionNumber = String.valueOf(v.no); vr.fullText = v.content;
            vr.publishedDate = v.publishedOn; vr.effectiveDate = v.effectiveOn; vr.versionStatus = v.no == current ? "Current" : "Superseded";
            vr.sourceUrl = v.no == current ? l.sourceUrl : old != null ? old.sourceUrl : l.sourceUrl;
            vr.sourceFilePath = old != null ? old.sourceFilePath : null;
            vr.createdAt = old != null && old.createdAt != null ? old.createdAt : v.updatedAt;
            vr.previousVersionId = v.previousNo == null ? null : idOf.get(v.previousNo);
            vr.changeNote = v.changeNote; vr.updatedAt = v.updatedAt;
            mongo.save(vr);
        }

        mongo.remove(Query.query(where("lawId").is(l.uuid)), LawTopic.class);
        Map<Integer, String> topicIds = mongo.findAll(TopicRecord.class).stream().collect(Collectors.toMap(t -> t.topicNo, t -> t.id));
        List<LawTopic> links = l.topicIds.stream().distinct().map(code -> topicIds.get(Sequences.number(code))).filter(id -> id != null).map(id -> {
            LawTopic t = new LawTopic();
            t.id = uuid(); t.lawId = l.uuid; t.topicId = id;
            return t;
        }).toList();
        if (!links.isEmpty()) mongo.insertAll(links);

        mongo.remove(Query.query(where("lawId").is(l.uuid)), LawPlant.class);
        List<LawPlant> plants = new ArrayList<>();
        for (int i = 0; i < l.plants.size(); i++) {
            LawPlant p = new LawPlant();
            p.id = uuid(); p.lawId = l.uuid; p.plantId = l.plants.get(i).plantId; p.relation = l.plants.get(i).relation; p.sortOrder = i;
            plants.add(p);
        }
        if (!plants.isEmpty()) mongo.insertAll(plants);
        return l;
    }
}
