package th.ac.ipm.auth.platform.master;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Table "Plant" of the combined database diagram: Plant_Id (PK), PlantName, Description. */
@Entity
@Table(name = "plants")
public class PlantRecord {
    @Id public String id; // Plant_Id (the registry's id, e.g. PLT-000123)
    public String plantName;
    @Column(columnDefinition = "TEXT") public String description;
}
