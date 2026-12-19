package th.ac.ipm.inspection.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** MongoDB document for DocumentRejectType lookup table (System 4). */
@Document(collection = "document_reject_types")
public class DocumentRejectTypeEntity {
    @Id
    @JsonIgnore
    private String mongoId;

    @Indexed(unique = true)
    @Field("RejectionType_Id")
    @JsonProperty("RejectionType_Id")
    private Integer rejectionTypeId;

    @Indexed(unique = true)
    @Field("ReasonCode")
    @JsonProperty("ReasonCode")
    private String reasonCode;

    @Field("ReasonTitleTH")
    @JsonProperty("ReasonTitleTH")
    private String reasonTitleTH;

    @Field("ReasonCategory")
    @JsonProperty("ReasonCategory")
    private String reasonCategory;

    @Field("IsActive")
    @JsonProperty("IsActive")
    private Boolean isActive;

    public DocumentRejectTypeEntity() {}

    public DocumentRejectTypeEntity(Integer rejectionTypeId, String reasonCode, String reasonTitleTH,
                                    String reasonCategory, Boolean isActive) {
        this.rejectionTypeId = rejectionTypeId;
        this.reasonCode = reasonCode;
        this.reasonTitleTH = reasonTitleTH;
        this.reasonCategory = reasonCategory;
        this.isActive = isActive;
    }

    public String getMongoId() { return mongoId; }
    public void setMongoId(String mongoId) { this.mongoId = mongoId; }
    public Integer getRejectionTypeId() { return rejectionTypeId; }
    public void setRejectionTypeId(Integer rejectionTypeId) { this.rejectionTypeId = rejectionTypeId; }
    public String getReasonCode() { return reasonCode; }
    public void setReasonCode(String reasonCode) { this.reasonCode = reasonCode; }
    public String getReasonTitleTH() { return reasonTitleTH; }
    public void setReasonTitleTH(String reasonTitleTH) { this.reasonTitleTH = reasonTitleTH; }
    public String getReasonCategory() { return reasonCategory; }
    public void setReasonCategory(String reasonCategory) { this.reasonCategory = reasonCategory; }
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }
}
