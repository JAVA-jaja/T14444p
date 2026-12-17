package th.ac.ipm.auth.plant.model;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import th.ac.ipm.auth.platform.jpa.StringListJsonConverter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "plant_varieties",
        indexes = {
                @Index(name = "idx_plant_varieties_status", columnList = "status"),
                @Index(name = "idx_plant_varieties_type", columnList = "plantType")
        }
)
public class PlantVariety {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(unique = true, nullable = false)
    @NotBlank(message = "ต้องระบุรหัสพันธุ์พืช")
    private String code;

    @NotBlank(message = "ต้องระบุชื่อพันธุ์พืช")
    private String name;

    @NotBlank(message = "ต้องระบุชนิดพืช")
    private String plantType;

    @Column(columnDefinition = "TEXT", nullable = false)
    @NotBlank(message = "ต้องระบุลักษณะประจำพันธุ์")
    private String traits;

    @Column(columnDefinition = "TEXT")
    private String origin;

    private String harvestPeriod;

    @Column(columnDefinition = "TEXT")
    private String diseaseResistance;

    @Column(columnDefinition = "TEXT")
    private String legalRestrictions;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @NotNull(message = "ต้องระบุสถานะพันธุ์พืช")
    private PlantStatus status;

    private String plantId;

    @Convert(converter = StringListJsonConverter.class)
    @Column(columnDefinition = "TEXT")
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
