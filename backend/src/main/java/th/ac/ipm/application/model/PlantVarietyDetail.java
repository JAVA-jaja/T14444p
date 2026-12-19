package th.ac.ipm.application.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.data.mongodb.core.mapping.Field;

/** Embedded plant variety detail matching PlantVarietyDetail in the Class Diagram. */
public class PlantVarietyDetail {
    @Field("Detail_Id")
    @JsonProperty("Detail_Id")
    private Integer detailId;

    @Field("Application_Id")
    @JsonProperty("Application_Id")
    private Integer applicationId;

    @Field("CropType")
    @JsonProperty("CropType")
    private String cropType;

    @Field("VarietyNameTH")
    @JsonProperty("VarietyNameTH")
    private String varietyNameTH;

    @Field("VarietyNameEN")
    @JsonProperty("VarietyNameEN")
    private String varietyNameEN;

    @Field("OriginHistory")
    @JsonProperty("OriginHistory")
    private String originHistory;

    @Field("MorphologyTrait")
    @JsonProperty("MorphologyTrait")
    private String morphologyTrait;

    @Field("PlantingLocation")
    @JsonProperty("PlantingLocation")
    private String plantingLocation;

    public PlantVarietyDetail() {}

    public PlantVarietyDetail(Integer detailId, Integer applicationId, String cropType, String varietyNameTH,
                              String varietyNameEN, String originHistory, String morphologyTrait, String plantingLocation) {
        this.detailId = detailId;
        this.applicationId = applicationId;
        this.cropType = cropType;
        this.varietyNameTH = varietyNameTH;
        this.varietyNameEN = varietyNameEN;
        this.originHistory = originHistory;
        this.morphologyTrait = morphologyTrait;
        this.plantingLocation = plantingLocation;
    }

    public Integer getDetailId() { return detailId; }
    public void setDetailId(Integer detailId) { this.detailId = detailId; }
    public Integer getApplicationId() { return applicationId; }
    public void setApplicationId(Integer applicationId) { this.applicationId = applicationId; }
    public String getCropType() { return cropType; }
    public void setCropType(String cropType) { this.cropType = cropType; }
    public String getVarietyNameTH() { return varietyNameTH; }
    public void setVarietyNameTH(String varietyNameTH) { this.varietyNameTH = varietyNameTH; }
    public String getVarietyNameEN() { return varietyNameEN; }
    public void setVarietyNameEN(String varietyNameEN) { this.varietyNameEN = varietyNameEN; }
    public String getOriginHistory() { return originHistory; }
    public void setOriginHistory(String originHistory) { this.originHistory = originHistory; }
    public String getMorphologyTrait() { return morphologyTrait; }
    public void setMorphologyTrait(String morphologyTrait) { this.morphologyTrait = morphologyTrait; }
    public String getPlantingLocation() { return plantingLocation; }
    public void setPlantingLocation(String plantingLocation) { this.plantingLocation = plantingLocation; }
}
