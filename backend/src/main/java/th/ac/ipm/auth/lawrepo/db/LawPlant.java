package th.ac.ipm.auth.lawrepo.db;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "LawPlant" (Law ↔ plant of ระบบทะเบียนพันธุ์พืช). Diagram: Law_Id (PK, FK), Plant_Id (PK) — unique pair.
 *  Added: relation (ใช้บังคับกับพันธุ์พืชนี้ / เกี่ยวกับการขึ้นทะเบียนพันธุ์ / มาตรฐานการผลิตพืชนี้ / อ้างอิงทั่วไป), sortOrder. */
@Document("law_plants")
@CompoundIndex(name = "law_plant", def = "{'lawId': 1, 'plantId': 1}", unique = true)
public class LawPlant {
    @Id public String id;
    public String lawId;
    public String plantId;
    public String relation;               // added
    public int sortOrder;                 // added
}
