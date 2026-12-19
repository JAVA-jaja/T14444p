package th.ac.ipm.auth.lawrepo.db;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "Law". Diagram: law_Id (PK), lawName, lawType, status, createdBy, createdAt, updatedAt.
 *  Added: lawNo (display code L1), source (name of the source, required on the 3.1 form), description, rev (optimistic locking).
 *  The source link is LawVersion.SourceUrl. */
@Document("laws")
public class LawRecord {
    @Id public String id;                 // law_Id (UUID)
    public String lawName;
    public String lawType;
    public String status;
    public String createdBy;
    public String createdAt;
    public String updatedAt;
    @Indexed(unique = true) public int lawNo; // added
    public String source;                 // added
    public String description;            // added
    @Version public Long rev;             // added
}
