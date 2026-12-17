package th.ac.ipm.auth.plant.model;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Entity
@Table(
        name = "plant_variety_histories",
        indexes = @Index(name = "idx_pv_history_variety", columnList = "varietyId")
)
public class PlantVarietyHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String varietyId;

    private String officerId;
    private String officerName;
    private String action; // CREATE | UPDATE | STATUS_CHANGE

    @Convert(converter = FieldChangeMapJsonConverter.class)
    @Column(columnDefinition = "TEXT")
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
