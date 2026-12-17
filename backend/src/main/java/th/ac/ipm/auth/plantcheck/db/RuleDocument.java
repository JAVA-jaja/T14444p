package th.ac.ipm.auth.plantcheck.db;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** Table "RuleDocument" (RuleVersion ↔ RequiredDocument). */
@Entity
@Table(
        name = "rule_documents",
        indexes = @Index(name = "idx_rule_doc_version", columnList = "ruleVersionId")
)
public class RuleDocument {
    @Id @JsonProperty("_id") public String id;                // RuleDocument_Id (UUID)
    @Column(columnDefinition = "TEXT") public String conditionNote;
    public boolean isMandatory = true;
    public String ruleVersionId;
    public String documentId;
    public int sortOrder;
}
