package th.ac.ipm.auth.platform.master;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** Demo reference copy of PlantVariety for PlantDirectory (distinct table so it never collides with plant_varieties). */
@Entity
@Table(
        name = "master_plant_varieties",
        indexes = @Index(name = "idx_master_pv_plant_id", columnList = "plantId")
)
public class PlantVarietyRecord {
    @Id public String id; // Variety id (the registry's id, e.g. VAR-123-01)
    public String name;
    @Column(columnDefinition = "TEXT") public String traits;
    public String photoUrl;
    public String updateAt;
    public String plantId;
}
