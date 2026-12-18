package th.ac.ipm.auth.lawrepo.db;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "RevisionHistory". Diagram: Revision_Id (PK), TargetType, ChangeType, ChangedBy, ChangedAt, ChangeDetails,
 *  Law_Id (FK), Version_Id (FK). Added: revisionNo (display code E1), before / after (shown on the edit history page). */
@Document("revision_history")
public class RevisionHistory {
    @Id public String id;                 // Revision_Id (UUID)
    public String targetType;             // Law | LawVersion
    public String changeType;             // เพิ่มกฎหมาย, แก้ไขเนื้อหา, …
    public String changedBy;
    public String changedAt;
    public String changeDetails;
    @Indexed public String lawId;
    public String versionId;
    @Indexed(unique = true) public int revisionNo; // added
    public String before;                 // added
    public String after;                  // added
}
