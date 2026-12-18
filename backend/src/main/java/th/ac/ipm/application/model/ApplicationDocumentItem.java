package th.ac.ipm.application.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import org.springframework.data.mongodb.core.mapping.Field;

/** Embedded attached document matching ApplicationDocument in the Class Diagram. */
public class ApplicationDocumentItem {
    @Field("Document_Id")
    @JsonProperty("Document_Id")
    private Integer documentId;

    @Field("Application_Id")
    @JsonProperty("Application_Id")
    private Integer applicationId;

    @Field("FileName")
    @JsonProperty("FileName")
    private String fileName;

    @Field("FileUrl")
    @JsonProperty("FileUrl")
    private String fileUrl;

    @Field("FileType")
    @JsonProperty("FileType")
    private String fileType;

    @Field("VerifyStatus")
    @JsonProperty("VerifyStatus")
    private String verifyStatus;

    @Field("OfficerRemark")
    @JsonProperty("OfficerRemark")
    private String officerRemark;

    @Field("RejectionType_Id")
    @JsonProperty("RejectionType_Id")
    private Integer rejectionTypeId;

    @Field("UploadedAt")
    @JsonProperty("UploadedAt")
    private Instant uploadedAt;

    public ApplicationDocumentItem() {}

    public ApplicationDocumentItem(Integer documentId, Integer applicationId, String fileName, String fileUrl,
                                   String fileType, String verifyStatus, String officerRemark, Instant uploadedAt) {
        this.documentId = documentId;
        this.applicationId = applicationId;
        this.fileName = fileName;
        this.fileUrl = fileUrl;
        this.fileType = fileType;
        this.verifyStatus = verifyStatus;
        this.officerRemark = officerRemark;
        this.uploadedAt = uploadedAt;
    }

    public Integer getDocumentId() { return documentId; }
    public void setDocumentId(Integer documentId) { this.documentId = documentId; }
    public Integer getApplicationId() { return applicationId; }
    public void setApplicationId(Integer applicationId) { this.applicationId = applicationId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }
    public String getVerifyStatus() { return verifyStatus; }
    public void setVerifyStatus(String verifyStatus) { this.verifyStatus = verifyStatus; }
    public String getOfficerRemark() { return officerRemark; }
    public void setOfficerRemark(String officerRemark) { this.officerRemark = officerRemark; }
    public Integer getRejectionTypeId() { return rejectionTypeId; }
    public void setRejectionTypeId(Integer rejectionTypeId) { this.rejectionTypeId = rejectionTypeId; }
    public Instant getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(Instant uploadedAt) { this.uploadedAt = uploadedAt; }
}
