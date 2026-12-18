package th.ac.ipm.application.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import org.springframework.data.mongodb.core.mapping.Field;

/** Embedded status audit log matching ApplicationStatusLog in the Class Diagram. */
public class ApplicationStatusLog {
    @Field("Log_Id")
    @JsonProperty("Log_Id")
    private Integer logId;

    @Field("Application_Id")
    @JsonProperty("Application_Id")
    private Integer applicationId;

    @Field("FromStatus")
    @JsonProperty("FromStatus")
    private String fromStatus;

    @Field("ToStatus")
    @JsonProperty("ToStatus")
    private String toStatus;

    @Field("ChangedByUser_Id")
    @JsonProperty("ChangedByUser_Id")
    private Integer changedByUserId;

    @Field("Remark")
    @JsonProperty("Remark")
    private String remark;

    @Field("Timestamp")
    @JsonProperty("Timestamp")
    private Instant timestamp;

    public ApplicationStatusLog() {}

    public ApplicationStatusLog(Integer logId, Integer applicationId, String fromStatus, String toStatus,
                                Integer changedByUserId, String remark, Instant timestamp) {
        this.logId = logId;
        this.applicationId = applicationId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedByUserId = changedByUserId;
        this.remark = remark;
        this.timestamp = timestamp;
    }

    public Integer getLogId() { return logId; }
    public void setLogId(Integer logId) { this.logId = logId; }
    public Integer getApplicationId() { return applicationId; }
    public void setApplicationId(Integer applicationId) { this.applicationId = applicationId; }
    public String getFromStatus() { return fromStatus; }
    public void setFromStatus(String fromStatus) { this.fromStatus = fromStatus; }
    public String getToStatus() { return toStatus; }
    public void setToStatus(String toStatus) { this.toStatus = toStatus; }
    public Integer getChangedByUserId() { return changedByUserId; }
    public void setChangedByUserId(Integer changedByUserId) { this.changedByUserId = changedByUserId; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
}
