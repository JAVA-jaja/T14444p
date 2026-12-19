package th.ac.ipm.application.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.data.mongodb.core.mapping.Field;

/** Embedded applicant snapshot matching (User)Applicant in the Class Diagram. */
public class ApplicantInfo {
    @Field("Applicant_Id")
    @JsonProperty("Applicant_Id")
    private Integer applicantId;

    @Field("FullName")
    @JsonProperty("FullName")
    private String fullName;

    @Field("Citizen_Id")
    @JsonProperty("Citizen_Id")
    private String citizenId;

    @Field("Phone")
    @JsonProperty("Phone")
    private String phone;

    @Field("Address")
    @JsonProperty("Address")
    private String address;

    public ApplicantInfo() {}

    public ApplicantInfo(Integer applicantId, String fullName, String citizenId, String phone, String address) {
        this.applicantId = applicantId;
        this.fullName = fullName;
        this.citizenId = citizenId;
        this.phone = phone;
        this.address = address;
    }

    public Integer getApplicantId() { return applicantId; }
    public void setApplicantId(Integer applicantId) { this.applicantId = applicantId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getCitizenId() { return citizenId; }
    public void setCitizenId(String citizenId) { this.citizenId = citizenId; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
}
