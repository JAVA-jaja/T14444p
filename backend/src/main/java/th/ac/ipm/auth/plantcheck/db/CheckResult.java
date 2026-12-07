package th.ac.ipm.auth.plantcheck.db;

import java.util.List;
import java.util.Map;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "CheckResult". Diagram: Result_Id (PK), OverallStatus, Summary, GeneratedAt.
 *  Added: warnings, varietyStatus (registration / protection of the variety at the time of the check). */
@Document("check_results")
public class CheckResult {
    @Id public String id;                // Result_Id (UUID)
    public String overallStatus;         // required | conditional | not_required | none
    public String summary;
    public String generatedAt;
    public List<String> warnings;        // added
    public Map<String, Object> varietyStatus; // added
}
