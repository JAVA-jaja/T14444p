package th.ac.ipm.auth.plantcheck.db;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "RequirementResult": one row per rule version that matched. Diagram: RequirementResultId (PK), Status,
 *  PermissionRequired, Explanation, Result_Id (FK), RuleVersionId (FK). Added: jurisdictionType (in the scope document),
 *  countryId, sortOrder. Title, documents and references are read from the rule version, which cannot change once published. */
@Document("requirement_results")
public class RequirementResult {
    @Id public String id;                // RequirementResultId (UUID)
    public String status;                // permit of the rule version: required | conditional | not_required
    public Boolean permissionRequired;   // true / false, null = depends on conditions
    public String explanation;
    @Indexed public String resultId;
    public String ruleVersionId;
    public String jurisdictionType;      // added
    public String countryId;             // added
    public int sortOrder;                // added
}
