package th.ac.ipm.auth.plantcheck.db;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** Table "RequirementResult": one row per rule version that matched. */
@Entity
@Table(
        name = "requirement_results",
        indexes = @Index(name = "idx_req_result_result_id", columnList = "resultId")
)
public class RequirementResult {
    @Id public String id;                // RequirementResultId (UUID)
    public String status;
    public Boolean permissionRequired;
    @Column(columnDefinition = "TEXT") public String explanation;
    public String resultId;
    public String ruleVersionId;
    public String jurisdictionType;
    public String countryId;
    public int sortOrder;
}
