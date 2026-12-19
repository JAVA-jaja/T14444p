package th.ac.ipm.auth.plant.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "plant_varieties")
public class PlantVariety {

    @Id
    private String id;

    @Indexed(unique = true)
    @NotBlank(message = "ต้องระบุรหัสพันธุ์พืช")
    private String code;

    @NotBlank(message = "ต้องระบุชื่อพันธุ์พืช")
    private String name;

    @NotBlank(message = "ต้องระบุชนิดพืช")
    private String plantType;

    @NotBlank(message = "ต้องระบุลักษณะประจำพันธุ์")
    private String traits;

    private String origin;
    private String harvestPeriod;
    private String diseaseResistance;
    private String legalRestrictions;

    @NotNull(message = "ต้องระบุสถานะพันธุ์พืช")
    private PlantStatus status;

    private String plantId;

    private List<String> photoUrls = new ArrayList<>();

    private Instant createdAt;
    private Instant updatedAt;

    @Version
    private Long version;

    public PlantVariety() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPlantType() { return plantType; }
    public void setPlantType(String plantType) { this.plantType = plantType; }

    public String getTraits() { return traits; }
    public void setTraits(String traits) { this.traits = traits; }

    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }

    public String getHarvestPeriod() { return harvestPeriod; }
    public void setHarvestPeriod(String harvestPeriod) { this.harvestPeriod = harvestPeriod; }

    public String getDiseaseResistance() { return diseaseResistance; }
    public void setDiseaseResistance(String diseaseResistance) { this.diseaseResistance = diseaseResistance; }

    public String getLegalRestrictions() { return legalRestrictions; }
    public void setLegalRestrictions(String legalRestrictions) { this.legalRestrictions = legalRestrictions; }

    public PlantStatus getStatus() { return status; }
    public void setStatus(PlantStatus status) { this.status = status; }

    public String getPlantId() { return plantId; }
    public void setPlantId(String plantId) { this.plantId = plantId; }

    public List<String> getPhotoUrls() { return photoUrls; }
    public void setPhotoUrls(List<String> photoUrls) {
        this.photoUrls = photoUrls != null ? new ArrayList<>(photoUrls) : new ArrayList<>();
    }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
