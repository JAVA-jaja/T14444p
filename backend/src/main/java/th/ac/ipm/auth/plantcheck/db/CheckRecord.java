package th.ac.ipm.auth.plantcheck.db;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** Table "CheckRecord": what the farmer chose. */
@Entity
@Table(
        name = "check_records",
        indexes = @Index(name = "idx_check_record_user", columnList = "userId")
)
public class CheckRecord {
    @Id public String id;                // Check_Id (UUID)
    public String destinationCountryId;
    public String activityType;
    public String checkedAt;
    public String userId;
    public String resultId;
    public String plantId;
    public String varietyId;
    public String savedAt;
}
