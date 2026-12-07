package th.ac.ipm.auth.plantcheck.db;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "RuleVersion". Diagram: RuleVersionId (PK), versionNumber, status, effectiveFrom, effectiveTo, changeNote, PublishedAt.
 *  Added: ruleId (FK of the Rule 1–1..* RuleVersion line), title, jurisdictionType, permit, conditions,
 *  checksVarietyStatus, createdAt, createdBy, publishedBy, lawsReviewedAt, lawsReviewedBy, plainSummary. */
@Document("rule_versions")
public class RuleVersion {
    @Id public String id;                // RuleVersionId (UUID)
    @Indexed public String ruleId;       // added FK → Rule
    public int versionNumber;
    public String status;                // RuleStatus: DRAFT → REVIEWED → PUBLISHED (data dictionary; the API uses lowercase)
    public String effectiveFrom;         // yyyy-MM-dd ("" = not set yet)
    public String effectiveTo;           // day before the next published version takes effect (null = open)
    public String changeNote;
    public String publishedAt;
    public String title;                 // added
    public String jurisdictionType;      // added (also on each RuleScope): TH | DEST
    public String permit;                // added: required | conditional | not_required
    public String conditions;            // added
    public String plainSummary;          // added: สรุปแบบเข้าใจง่ายสำหรับเกษตรกร (optional, one point per line), reviewed with the version
    public boolean checksVarietyStatus;  // added
    public String createdAt;             // added
    public String createdBy;             // added
    public String publishedBy;           // added
    public String lawsReviewedAt;        // added: Admin checked that a later change of a cited law does not affect this version
    public String lawsReviewedBy;        // added
}
