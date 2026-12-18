package th.ac.ipm.inspection.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** MongoDB document for InspectionRecord (System 4). */
@Document(collection = "inspection_records")
public class InspectionRecordEntity {
    @Id
    @JsonIgnore
    private String mongoId;

    @Indexed(unique = true)
    @Field("Inspection_Id")
    @JsonProperty("Inspection_Id")
    private Integer inspectionId;

    @Indexed
    @Field("Application_Id")
    @JsonProperty("Application_Id")
    private Integer applicationId;

    @Field("Officer_Id")
    @JsonProperty("Officer_Id")
    private Integer officerId;

    @Field("IsDocumentComplete")
    @JsonProperty("IsDocumentComplete")
    private Boolean isDocumentComplete;

    @Field("IsQualificationPassed")
    @JsonProperty("IsQualificationPassed")
    private Boolean isQualificationPassed;

    @Field("InspectionResult")
    @JsonProperty("InspectionResult")
    private String inspectionResult;

    @Field("AdditionalDocRequest")
    @JsonProperty("AdditionalDocRequest")
    private String additionalDocRequest;

    @Field("OfficerComment")
    @JsonProperty("OfficerComment")
    private String officerComment;

    @Field("InspectedAt")
    @JsonProperty("InspectedAt")
    private Instant inspectedAt;

    public String getMongoId() { return mongoId; }
    public void setMongoId(String mongoId) { this.mongoId = mongoId; }
    public Integer getInspectionId() { return inspectionId; }
    public void setInspectionId(Integer inspectionId) { this.inspectionId = inspectionId; }
    public Integer getApplicationId() { return applicationId; }
    public void setApplicationId(Integer applicationId) { this.applicationId = applicationId; }
    public Integer getOfficerId() { return officerId; }
    public void setOfficerId(Integer officerId) { this.officerId = officerId; }
    public Boolean getIsDocumentComplete() { return isDocumentComplete; }
    public void setIsDocumentComplete(Boolean isDocumentComplete) { this.isDocumentComplete = isDocumentComplete; }
    public Boolean getIsQualificationPassed() { return isQualificationPassed; }
    public void setIsQualificationPassed(Boolean isQualificationPassed) { this.isQualificationPassed = isQualificationPassed; }
    public String getInspectionResult() { return inspectionResult; }
    public void setInspectionResult(String inspectionResult) { this.inspectionResult = inspectionResult; }
    public String getAdditionalDocRequest() { return additionalDocRequest; }
    public void setAdditionalDocRequest(String additionalDocRequest) { this.additionalDocRequest = additionalDocRequest; }
    public String getOfficerComment() { return officerComment; }
    public void setOfficerComment(String officerComment) { this.officerComment = officerComment; }
    public Instant getInspectedAt() { return inspectedAt; }
    public void setInspectedAt(Instant inspectedAt) { this.inspectedAt = inspectedAt; }
}
