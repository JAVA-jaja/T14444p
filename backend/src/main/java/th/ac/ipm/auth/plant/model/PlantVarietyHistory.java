package th.ac.ipm.auth.plant.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Document(collection = "plant_variety_histories")
public class PlantVarietyHistory {

    @Id
    private String id;

    @Indexed
    private String varietyId;

    private String officerId;
    private String officerName;
    private String action; // CREATE | UPDATE | STATUS_CHANGE
    private Map<String, FieldChange> changedData = new LinkedHashMap<>();
    private Instant updatedAt;

    public PlantVarietyHistory() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getVarietyId() { return varietyId; }
    public void setVarietyId(String varietyId) { this.varietyId = varietyId; }

    public String getOfficerId() { return officerId; }
    public void setOfficerId(String officerId) { this.officerId = officerId; }

    public String getOfficerName() { return officerName; }
    public void setOfficerName(String officerName) { this.officerName = officerName; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public Map<String, FieldChange> getChangedData() { return changedData; }
    public void setChangedData(Map<String, FieldChange> changedData) {
        this.changedData = changedData != null ? new LinkedHashMap<>(changedData) : new LinkedHashMap<>();
    }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
