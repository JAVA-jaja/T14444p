package th.ac.ipm.auth.plant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import th.ac.ipm.auth.plant.model.PlantStatus;

import java.util.List;

public class PlantVarietyRequest {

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
    private Long version;
    private List<String> removePhotoUrls;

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

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public List<String> getRemovePhotoUrls() { return removePhotoUrls; }
    public void setRemovePhotoUrls(List<String> removePhotoUrls) { this.removePhotoUrls = removePhotoUrls; }
}
