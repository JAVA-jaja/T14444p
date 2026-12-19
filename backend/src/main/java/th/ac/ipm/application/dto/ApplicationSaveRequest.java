package th.ac.ipm.application.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import th.ac.ipm.application.model.ApplicantInfo;
import th.ac.ipm.application.model.ApplicationDocumentItem;
import th.ac.ipm.application.model.PlantVarietyDetail;

public class ApplicationSaveRequest {
    @NotBlank(message = "กรุณาเลือกประเภทคำขอ")
    @JsonProperty("ApplicationType")
    private String applicationType;

    @JsonProperty("Applicant_Id")
    private Integer applicantId;

    @JsonProperty("Applicant")
    private ApplicantInfo applicant;

    @JsonProperty("PlantVarietyDetail")
    private PlantVarietyDetail plantVarietyDetail;

    @JsonProperty("Documents")
    private List<ApplicationDocumentItem> documents;

    private boolean submitNow;

    public String getApplicationType() { return applicationType; }
    public void setApplicationType(String applicationType) { this.applicationType = applicationType; }
    public Integer getApplicantId() { return applicantId; }
    public void setApplicantId(Integer applicantId) { this.applicantId = applicantId; }
    public ApplicantInfo getApplicant() { return applicant; }
    public void setApplicant(ApplicantInfo applicant) { this.applicant = applicant; }
    public PlantVarietyDetail getPlantVarietyDetail() { return plantVarietyDetail; }
    public void setPlantVarietyDetail(PlantVarietyDetail plantVarietyDetail) { this.plantVarietyDetail = plantVarietyDetail; }
    public List<ApplicationDocumentItem> getDocuments() { return documents; }
    public void setDocuments(List<ApplicationDocumentItem> documents) { this.documents = documents; }
    public boolean isSubmitNow() { return submitNow; }
    public void setSubmitNow(boolean submitNow) { this.submitNow = submitNow; }
}
