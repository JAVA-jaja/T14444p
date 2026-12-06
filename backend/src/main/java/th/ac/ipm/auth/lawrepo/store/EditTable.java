package th.ac.ipm.auth.lawrepo.store;

import java.util.List;
import java.util.Map;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.lawrepo.db.RevisionHistory;
import th.ac.ipm.auth.lawrepo.model.EditRecord;
import th.ac.ipm.auth.platform.Sequences;

/** Edit history in table RevisionHistory. */
@Component
public class EditTable {
    private final MongoTemplate mongo;
    private final LawTable laws;

    public EditTable(MongoTemplate mongo, LawTable laws) { this.mongo = mongo; this.laws = laws; }

    public List<EditRecord> findAll() {
        Map<String, String> codes = laws.lawCodes();
        Map<String, LawTable.VersionRef> index = laws.versionIndex();
        return mongo.findAll(RevisionHistory.class).stream().map(r -> {
            EditRecord e = new EditRecord();
            e.id = "E" + r.revisionNo; e.lawId = codes.get(r.lawId);
            e.versionNo = r.versionId == null || !index.containsKey(r.versionId) ? null : index.get(r.versionId).no();
            e.editedBy = r.changedBy; e.editedAt = r.changedAt; e.type = r.changeType; e.detail = r.changeDetails; e.before = r.before; e.after = r.after;
            return e;
        }).toList();
    }

    /** @param lawUuid / versionUuid row ids (a new law is written after its first edit record). */
    public void save(EditRecord e, String lawUuid, String versionUuid) {
        RevisionHistory r = new RevisionHistory();
        r.id = LawTable.uuid(); r.revisionNo = Sequences.number(e.id);
        r.targetType = versionUuid == null ? "Law" : "LawVersion"; r.changeType = e.type; r.changedBy = e.editedBy; r.changedAt = e.editedAt;
        r.changeDetails = e.detail; r.lawId = lawUuid; r.versionId = versionUuid; r.before = e.before; r.after = e.after;
        mongo.insert(r);
    }
    public void saveAll(List<EditRecord> all) {
        for (EditRecord e : all) {
            String law = laws.lawUuid(e.lawId);
            save(e, law, laws.versionUuid(law, e.versionNo));
        }
    }
}
