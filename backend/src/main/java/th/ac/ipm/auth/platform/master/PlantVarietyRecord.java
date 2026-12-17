package th.ac.ipm.auth.platform.master;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "PlantVariety" of the combined database diagram: id (PK), Name, Traits, Photo_url, UpdateAt, Plant_Id (FK).
 *  Owner: ระบบทะเบียนพันธุ์พืช — demo copy (ข้อมูลสาธิต) until that system has an API. */
@Document("plant_varieties")
public class PlantVarietyRecord {
    @Id public String id; // Variety id (the registry's id, e.g. VAR-123-01)
    public String name;
    public String traits;
    public String photoUrl;
    public String updateAt;
    @Indexed public String plantId;
}
