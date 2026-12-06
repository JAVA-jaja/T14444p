package th.ac.ipm.auth.lawrepo.store;

import java.util.List;
import java.util.Map;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.lawrepo.db.VerificationHistory;
import th.ac.ipm.auth.lawrepo.model.Verification;
import th.ac.ipm.auth.platform.Sequences;

/** Verification results in table VerificationHistory. Target / result are stored with the names of the scope document
 *  (Law, LawVersion, LawSummary · Approved, NeedsRevision) and shown to the web page as main/version/summary · pass/fail. */
@Component
public class VerificationTable {
    private static final Map<String, String> TARGET = Map.of("main", "Law", "version", "LawVersion", "summary", "LawSummary");
    private static final Map<String, String> TARGET_BACK = Map.of("Law", "main", "LawVersion", "version", "LawSummary", "summary");
    private static final Map<String, String> RESULT = Map.of("pass", "Approved", "fail", "NeedsRevision");
    private static final Map<String, String> RESULT_BACK = Map.of("Approved", "pass", "NeedsRevision", "fail");

    private final MongoTemplate mongo;
    private final LawTable laws;
    private final SummaryTable summaries;

    public VerificationTable(MongoTemplate mongo, LawTable laws, SummaryTable summaries) { this.mongo = mongo; this.laws = laws; this.summaries = summaries; }

    public List<Verification> findAll() {
        Map<String, String> codes = laws.lawCodes();
        Map<String, LawTable.VersionRef> index = laws.versionIndex();
        return mongo.findAll(VerificationHistory.class).stream().map(r -> {
            Verification v = new Verification();
            v.id = "V" + r.verificationNo; v.lawId = codes.get(r.lawId); v.target = TARGET_BACK.get(r.targetType);
            v.versionNo = r.versionId == null || !index.containsKey(r.versionId) ? null : index.get(r.versionId).no();
            v.result = RESULT_BACK.get(r.verificationResult); v.note = r.verificationNote; v.verifiedBy = r.verifiedBy; v.verifiedAt = r.verifiedAt;
            return v;
        }).toList();
    }

    public void save(Verification v) {
        VerificationHistory r = new VerificationHistory();
        r.id = LawTable.uuid(); r.verificationNo = Sequences.number(v.id);
        r.targetType = TARGET.get(v.target); r.verificationResult = RESULT.get(v.result); r.verificationNote = v.note;
        r.verifiedBy = v.verifiedBy; r.verifiedAt = v.verifiedAt;
        r.lawId = laws.lawUuid(v.lawId);
        r.versionId = laws.versionUuid(r.lawId, v.versionNo);
        if ("summary".equals(v.target) && r.versionId != null) {
            r.summaryId = summaries.firstRowId(r.versionId);
            summaries.setStatus(r.versionId, r.verificationResult);
        }
        mongo.insert(r);
    }
    /** In time order, so each summary ends with the status of its latest verification. */
    public void saveAll(List<Verification> all) {
        all.stream().sorted(java.util.Comparator.comparing((Verification v) -> v.verifiedAt)).forEach(this::save);
    }
}
