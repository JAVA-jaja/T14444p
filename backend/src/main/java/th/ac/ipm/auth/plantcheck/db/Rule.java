package th.ac.ipm.auth.plantcheck.db;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** Table "Rule (ข้อกำหนด)" of the combined database diagram. */
@Entity
@Table(name = "rules")
public class Rule {
    @Id @JsonProperty("_id") public String id;                // Rule_Id (UUID)
    @Column(columnDefinition = "TEXT") public String ruleName;
    @Column(columnDefinition = "TEXT") public String description;
    public String ruleVersionId;
    @Column(unique = true) public int ruleNo;
    @Version public Long rev;
}
