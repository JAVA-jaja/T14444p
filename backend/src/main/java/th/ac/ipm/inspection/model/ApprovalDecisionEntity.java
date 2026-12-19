package th.ac.ipm.inspection.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** MongoDB document for ApprovalDecision (System 4). */
@Document(collection = "approval_decisions")
public class ApprovalDecisionEntity {
    @Id
    @JsonIgnore
    private String mongoId;

    @Indexed(unique = true)
    @Field("Approval_Id")
    @JsonProperty("Approval_Id")
    private Integer approvalId;

    @Indexed(unique = true)
    @Field("Application_Id")
    @JsonProperty("Application_Id")
    private Integer applicationId;

    @Field("Officer_Id")
    @JsonProperty("Officer_Id")
    private Integer officerId;

    @Field("Decision")
    @JsonProperty("Decision")
    private String decision;

    @Field("DecisionReason")
    @JsonProperty("DecisionReason")
    private String decisionReason;

    @Field("DecidedAt")
    @JsonProperty("DecidedAt")
    private Instant decidedAt;

    public String getMongoId() { return mongoId; }
    public void setMongoId(String mongoId) { this.mongoId = mongoId; }
    public Integer getApprovalId() { return approvalId; }
    public void setApprovalId(Integer approvalId) { this.approvalId = approvalId; }
    public Integer getApplicationId() { return applicationId; }
    public void setApplicationId(Integer applicationId) { this.applicationId = applicationId; }
    public Integer getOfficerId() { return officerId; }
    public void setOfficerId(Integer officerId) { this.officerId = officerId; }
    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }
    public String getDecisionReason() { return decisionReason; }
    public void setDecisionReason(String decisionReason) { this.decisionReason = decisionReason; }
    public Instant getDecidedAt() { return decidedAt; }
    public void setDecidedAt(Instant decidedAt) { this.decidedAt = decidedAt; }
}
