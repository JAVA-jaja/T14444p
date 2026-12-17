package th.ac.ipm.auth.plantcheck.service;

import static org.springframework.data.mongodb.core.query.Criteria.where;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

/** READ ONLY view of the tables of ระบบคลังกฎหมายและมาตรฐาน ("laws" = Law, "law_versions" = LawVersion in the database
 *  document), so this subsystem does not depend on that subsystem's code. It never writes these tables: laws are added
 *  and edited only in ระบบคลังกฎหมายและมาตรฐาน. When the tables are empty every answer is empty (no made-up data). */
@Component
public class LawReader {
    static final String LAWS = "laws", VERSIONS = "law_versions";

    /** What this subsystem needs to notice that a cited law changed: its status (and when the law row last changed) and
     *  its newest version (number, when it was added to the repository, when it takes effect, when it was last edited). */
    public record LawState(String code, String name, String status, String updatedAt, int latestNo, String latestAddedAt,
                           String latestEffectiveOn, String latestUpdatedAt) { }

    /** A cited law with its newest version: shown with a requirement (source, version, wording of the cited sections). */
    public record LawInfo(String code, String name, String status, String source, String sourceUrl, Integer versionNo,
                          String publishedOn, String effectiveOn, String changeNote, String updatedAt, String content) { }

    private final MongoTemplate mongo;

    public LawReader(MongoTemplate mongo) { this.mongo = mongo; }

    /** Law code (L1) → state. */
    public Map<String, LawState> states() {
        Map<String, Document> newest = new LinkedHashMap<>();
        for (Document v : mongo.findAll(Document.class, VERSIONS)) {
            Document cur = newest.get(v.getString("lawId"));
            if (cur == null || no(v) > no(cur)) newest.put(v.getString("lawId"), v);
        }
        Map<String, LawState> out = new LinkedHashMap<>();
        for (Document law : mongo.findAll(Document.class, LAWS)) {
            Document v = newest.get(id(law));
            String code = code(law);
            out.put(code, new LawState(code, law.getString("lawName"), law.getString("status"), law.getString("updatedAt"),
                    v == null ? 0 : no(v), v == null ? null : v.getString("createdAt"), v == null ? null : v.getString("effectiveDate"),
                    v == null ? null : v.getString("updatedAt")));
        }
        return out;
    }

    /** One law by its code (L1) with its newest version. */
    public Optional<LawInfo> law(String code) {
        Document law = byCode(code);
        if (law == null) return Optional.empty();
        List<Document> versions = new ArrayList<>(mongo.find(Query.query(where("lawId").is(id(law))), Document.class, VERSIONS));
        versions.sort(Comparator.comparingInt(LawReader::no));
        Document newest = versions.isEmpty() ? null : versions.get(versions.size() - 1);
        // the source link is kept with the version marked Current (else the newest one), as in ระบบคลังกฎหมายและมาตรฐาน
        String sourceUrl = versions.stream().filter(v -> "Current".equals(v.getString("versionStatus"))).map(v -> v.getString("sourceUrl"))
                .reduce((a, b) -> b).orElse(newest == null ? null : newest.getString("sourceUrl"));
        return Optional.of(new LawInfo(code(law), law.getString("lawName"), law.getString("status"), law.getString("source"), sourceUrl,
                newest == null ? null : no(newest), str(newest, "publishedDate"), str(newest, "effectiveDate"), str(newest, "changeNote"),
                str(newest, "updatedAt"), str(newest, "fullText")));
    }

    /** Law code (L1) → Law.law_Id, or null when there is no such law. */
    public String lawUuid(String code) { Document law = byCode(code); return law == null ? null : id(law); }

    /** Law.law_Id → law code (L1). A stored value that is already a code is returned as is. */
    public String lawCode(String lawUuid) {
        if (lawUuid == null) return null;
        if (lawUuid.matches("L\\d+")) return lawUuid;
        Document law = mongo.findById(lawUuid, Document.class, LAWS);
        return law == null ? null : code(law);
    }

    private Document byCode(String code) {
        if (code == null || !code.matches("L\\d+")) return null;
        return mongo.findOne(Query.query(where("lawNo").is(Integer.parseInt(code.substring(1)))), Document.class, LAWS);
    }

    private static String id(Document d) { Object id = d.get("_id"); return id == null ? null : id.toString(); }
    private static String code(Document law) { Object n = law.get("lawNo"); return n instanceof Number x ? "L" + x.intValue() : null; }
    private static String str(Document d, String key) { return d == null ? null : d.getString(key); }
    /** versionNumber is stored as text ("1", "2", …). */
    static int no(Document v) {
        Object n = v.get("versionNumber");
        String digits = n == null ? "" : n.toString().replaceAll("\\D", "");
        return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    }
}
