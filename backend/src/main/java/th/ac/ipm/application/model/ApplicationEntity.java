package th.ac.ipm.application.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** MongoDB root document for applications (System 3 & System 4 shared core entity). */
@Document(collection = "applications")
public class ApplicationEntity {
    @Id
    @JsonIgnore
    private String mongoId;

    @Indexed(unique = true)
    @Field("Application_Id")
    @JsonProperty("Application_Id")
    private Integer applicationId;

    @Indexed(unique = true)
    @Field("ApplicationNo")
    @JsonProperty("ApplicationNo")
    private String applicationNo;

    @Field("Applicant_Id")
    @JsonProperty("Applicant_Id")
    private Integer applicantId;

    @Field("Applicant")
    @JsonProperty("Applicant")
    private ApplicantInfo applicant;

    @Field("ApplicationType")
    @JsonProperty("ApplicationType")
    private String applicationType;

    @Indexed
    @Field("CurrentStatus")
    @JsonProperty("CurrentStatus")
    private String currentStatus;

    @Field("CancelReason")
    @JsonProperty("CancelReason")
    private String cancelReason;

    @Field("CreatedAt")
    @JsonProperty("CreatedAt")
    private Instant createdAt;

    @Field("SubmittedAt")
    @JsonProperty("SubmittedAt")
    private Instant submittedAt;

    @Field("CancelledAt")
    @JsonProperty("CancelledAt")
    private Instant cancelledAt;

    @Field("ApprovedAt")
    @JsonProperty("ApprovedAt")
    private Instant approvedAt;

    @Field("UpdatedAt")
    @JsonProperty("UpdatedAt")
    private Instant updatedAt;

    @Field("PlantVarietyDetail")
    @JsonProperty("PlantVarietyDetail")
    private PlantVarietyDetail plantVarietyDetail;

    @Field("Documents")
    @JsonProperty("Documents")
    private List<ApplicationDocumentItem> documents = new ArrayList<>();

    @Field("StatusLogs")
    @JsonProperty("StatusLogs")
    private List<ApplicationStatusLog> statusLogs = new ArrayList<>();

    public String getMongoId() { return mongoId; }
    public void setMongoId(String mongoId) { this.mongoId = mongoId; }
    public Integer getApplicationId() { return applicationId; }
    public void setApplicationId(Integer applicationId) { this.applicationId = applicationId; }
    public String getApplicationNo() { return applicationNo; }
    public void setApplicationNo(String applicationNo) { this.applicationNo = applicationNo; }
    public Integer getApplicantId() { return applicantId; }
    public void setApplicantId(Integer applicantId) { this.applicantId = applicantId; }
    public ApplicantInfo getApplicant() { return applicant; }
    public void setApplicant(ApplicantInfo applicant) { this.applicant = applicant; }
    public String getApplicationType() { return applicationType; }
    public void setApplicationType(String applicationType) { this.applicationType = applicationType; }
    public String getCurrentStatus() { return currentStatus; }
    public void setCurrentStatus(String currentStatus) { this.currentStatus = currentStatus; }
    public String getCancelReason() { return cancelReason; }
    public void setCancelReason(String cancelReason) { this.cancelReason = cancelReason; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
    public Instant getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(Instant cancelledAt) { this.cancelledAt = cancelledAt; }
    public Instant getApprovedAt() { return approvedAt; }
    public void setApprovedAt(Instant approvedAt) { this.approvedAt = approvedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public PlantVarietyDetail getPlantVarietyDetail() { return plantVarietyDetail; }
    public void setPlantVarietyDetail(PlantVarietyDetail plantVarietyDetail) { this.plantVarietyDetail = plantVarietyDetail; }
    public List<ApplicationDocumentItem> getDocuments() { return documents; }
    public void setDocuments(List<ApplicationDocumentItem> documents) { this.documents = documents != null ? documents : new ArrayList<>(); }
    public List<ApplicationStatusLog> getStatusLogs() { return statusLogs; }
    public void setStatusLogs(List<ApplicationStatusLog> statusLogs) { this.statusLogs = statusLogs != null ? statusLogs : new ArrayList<>(); }
}
