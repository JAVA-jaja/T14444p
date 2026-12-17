package th.ac.ipm.auth.plantcheck.db;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "CheckRecord": what the farmer chose. Diagram: Check_Id (PK), destinationCountry_Id, ActivityType, CheckedAt,
 *  User_id (FK), Result_Id (FK), Plant_Id (FK). Added: varietyId (the variety chosen, or "unknown"), savedAt. */
@Document("check_records")
public class CheckRecord {
    @Id public String id;                // Check_Id (UUID)
    public String destinationCountryId;
    public String activityType;
    public String checkedAt;
    @Indexed public String userId;       // signed-in user (temporary: the name sent by the web page)
    public String resultId;
    public String plantId;
    public String varietyId;             // added
    public String savedAt;               // added
}
