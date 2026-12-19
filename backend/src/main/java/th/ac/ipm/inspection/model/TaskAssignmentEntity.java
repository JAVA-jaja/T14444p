package th.ac.ipm.inspection.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** MongoDB document for TaskAssignment (System 4). */
@Document(collection = "task_assignments")
public class TaskAssignmentEntity {
    @Id
    @JsonIgnore
    private String mongoId;

    @Indexed(unique = true)
    @Field("Assignment_Id")
    @JsonProperty("Assignment_Id")
    private Integer assignmentId;

    @Indexed(unique = true)
    @Field("Application_Id")
    @JsonProperty("Application_Id")
    private Integer applicationId;

    @Field("AssignedOfficer_Id")
    @JsonProperty("AssignedOfficer_Id")
    private Integer assignedOfficerId;

    @Field("AssignedOfficerName")
    @JsonProperty("AssignedOfficerName")
    private String assignedOfficerName;

    @Field("AssignedByAdmin_Id")
    @JsonProperty("AssignedByAdmin_Id")
    private Integer assignedByAdminId;

    @Field("PriorityLevel")
    @JsonProperty("PriorityLevel")
    private String priorityLevel;

    @Field("AssignmentStatus")
    @JsonProperty("AssignmentStatus")
    private String assignmentStatus;

    @Field("AssignedAt")
    @JsonProperty("AssignedAt")
    private Instant assignedAt;

    @Field("AcceptedAt")
    @JsonProperty("AcceptedAt")
    private Instant acceptedAt;

    public String getMongoId() { return mongoId; }
    public void setMongoId(String mongoId) { this.mongoId = mongoId; }
    public Integer getAssignmentId() { return assignmentId; }
    public void setAssignmentId(Integer assignmentId) { this.assignmentId = assignmentId; }
    public Integer getApplicationId() { return applicationId; }
    public void setApplicationId(Integer applicationId) { this.applicationId = applicationId; }
    public Integer getAssignedOfficerId() { return assignedOfficerId; }
    public void setAssignedOfficerId(Integer assignedOfficerId) { this.assignedOfficerId = assignedOfficerId; }
    public String getAssignedOfficerName() { return assignedOfficerName; }
    public void setAssignedOfficerName(String assignedOfficerName) { this.assignedOfficerName = assignedOfficerName; }
    public Integer getAssignedByAdminId() { return assignedByAdminId; }
    public void setAssignedByAdminId(Integer assignedByAdminId) { this.assignedByAdminId = assignedByAdminId; }
    public String getPriorityLevel() { return priorityLevel; }
    public void setPriorityLevel(String priorityLevel) { this.priorityLevel = priorityLevel; }
    public String getAssignmentStatus() { return assignmentStatus; }
    public void setAssignmentStatus(String assignmentStatus) { this.assignmentStatus = assignmentStatus; }
    public Instant getAssignedAt() { return assignedAt; }
    public void setAssignedAt(Instant assignedAt) { this.assignedAt = assignedAt; }
    public Instant getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(Instant acceptedAt) { this.acceptedAt = acceptedAt; }
}
