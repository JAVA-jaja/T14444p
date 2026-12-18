package th.ac.ipm.auth.lawrepo.db;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "LawVersion". Diagram: Version_Id (PK), versionNumber, FullText, PublishedDate, EffectiveDate, VersionStatus,
 *  SourceUrl, sourceFilePath, createdAt, law_Id (FK), previousVersion_Id (FK). Added: changeNote (what changed from the
 *  previous version, shown on the version timeline), updatedAt. */
@Document("law_versions")
public class LawVersionRecord {
    @Id public String id;                 // Version_Id (UUID)
    public String versionNumber;          // "1", "2", …
    public String fullText;
    public String publishedDate;          // yyyy-MM-dd ("" = not entered yet)
    public String effectiveDate;          // yyyy-MM-dd ("" = not entered yet)
    public String versionStatus;          // Current | Superseded
    public String sourceUrl;
    public String sourceFilePath;         // not used yet (no PDF upload in the scope)
    public String createdAt;
    @Indexed public String lawId;
    public String previousVersionId;
    public String changeNote;             // added
    public String updatedAt;              // added
}
