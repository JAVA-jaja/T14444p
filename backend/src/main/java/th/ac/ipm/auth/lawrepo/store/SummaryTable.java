package th.ac.ipm.auth.lawrepo.store;

import static org.springframework.data.mongodb.core.query.Criteria.where;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.lawrepo.db.LawSummaryRecord;
import th.ac.ipm.auth.lawrepo.model.LawSummary;

/** Summaries in table LawSummary: one row per section, grouped back by version. */
@Component
public class SummaryTable {
    private final MongoTemplate mongo;
    private final LawTable laws;

    public SummaryTable(MongoTemplate mongo, LawTable laws) { this.mongo = mongo; this.laws = laws; }

    public List<LawSummary> findAll() {
        Map<String, LawTable.VersionRef> index = laws.versionIndex();
        Map<String, List<LawSummaryRecord>> byVersion = mongo.findAll(LawSummaryRecord.class).stream()
                .collect(Collectors.groupingBy(s -> s.versionId, LinkedHashMap::new, Collectors.toList()));
        List<LawSummary> out = new ArrayList<>();
        byVersion.forEach((versionId, rows) -> {
            LawTable.VersionRef ref = index.get(versionId);
            if (ref == null) return;
            LawSummary s = new LawSummary();
            s.lawId = ref.lawCode(); s.versionNo = ref.no();
            s.updatedAt = rows.stream().map(r -> r.updatedAt).filter(x -> x != null).max(String::compareTo).orElse(null);
            s.sections = rows.stream().sorted(Comparator.comparingInt(r -> r.sortOrder)).map(r -> new LawSummary.Section(r.summaryType, r.summaryContent)).toList();
            out.add(s);
        });
        return out;
    }

    /** Row of the first section of a version's summary (null when the version has no summary). */
    public String firstRowId(String versionId) {
        LawSummaryRecord r = mongo.find(Query.query(where("versionId").is(versionId)), LawSummaryRecord.class).stream()
                .min(Comparator.comparingInt(x -> x.sortOrder)).orElse(null);
        return r == null ? null : r.id;
    }

    /** summaryStatus of every section of a version's summary (after a verification). */
    public void setStatus(String versionId, String status) {
        mongo.updateMulti(Query.query(where("versionId").is(versionId)), Update.update("summaryStatus", status), LawSummaryRecord.class);
    }

    /** Replace the summary of one version (summaryStatus back to Pending). createdBy stays the author of the first summary. */
    public void save(LawSummary s, String user) {
        String versionId = laws.versionUuid(laws.lawUuid(s.lawId), s.versionNo);
        if (versionId == null) return;
        String createdBy = mongo.find(Query.query(where("versionId").is(versionId)), LawSummaryRecord.class).stream()
                .map(r -> r.createdBy).filter(x -> x != null).findFirst().orElse(user);
        saveAll(createdBy, List.of(s));
    }

    public void saveAll(String createdBy, List<LawSummary> all) {
        for (LawSummary s : all) {
            String versionId = laws.versionUuid(laws.lawUuid(s.lawId), s.versionNo);
            if (versionId == null) continue;
            mongo.remove(Query.query(where("versionId").is(versionId)), LawSummaryRecord.class);
            List<LawSummaryRecord> rows = new ArrayList<>();
            for (int i = 0; i < s.sections.size(); i++) {
                LawSummaryRecord r = new LawSummaryRecord();
                r.id = LawTable.uuid(); r.versionId = versionId; r.sortOrder = i;
                r.summaryType = s.sections.get(i).title(); r.summaryContent = s.sections.get(i).body();
                r.summaryStatus = "Pending"; r.createdBy = createdBy; r.changedAt = s.updatedAt; r.updatedAt = s.updatedAt;
                rows.add(r);
            }
            mongo.insertAll(rows);
        }
    }
}
