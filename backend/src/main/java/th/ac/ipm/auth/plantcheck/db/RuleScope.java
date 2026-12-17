package th.ac.ipm.auth.plantcheck.db;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** Table "RuleScope": one row per plant × activity × (country) × (variety). */
@Entity
@Table(
        name = "rule_scopes",
        indexes = @Index(name = "idx_rule_scope_version", columnList = "ruleVersionId")
)
public class RuleScope {
    @Id @JsonProperty("_id") public String id;                // Scope_Id (UUID)
    public String activityType;
    public String jurisdictionType;
    public String ruleVersionId;
    public String plantId;
    public String countryId;
    public String varietyId;
    public int rowNo;
}
