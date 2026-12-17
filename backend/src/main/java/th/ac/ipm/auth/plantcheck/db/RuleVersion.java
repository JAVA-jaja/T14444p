package th.ac.ipm.auth.plantcheck.db;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** Table "RuleVersion". */
@Entity
@Table(
        name = "rule_versions",
        indexes = @Index(name = "idx_rule_version_rule", columnList = "ruleId")
)
public class RuleVersion {
    @Id @JsonProperty("_id") public String id;                // RuleVersionId (UUID)
    public String ruleId;
    public int versionNumber;
    public String status;
    public String effectiveFrom;
    public String effectiveTo;
    @Column(columnDefinition = "TEXT") public String changeNote;
    public String publishedAt;
    @Column(columnDefinition = "TEXT") public String title;
    public String jurisdictionType;
    public String permit;
    @Column(columnDefinition = "TEXT") public String conditions;
    @Column(columnDefinition = "TEXT") public String plainSummary;
    public boolean checksVarietyStatus;
    public String createdAt;
    public String createdBy;
    public String publishedBy;
    public String lawsReviewedAt;
    public String lawsReviewedBy;
}
