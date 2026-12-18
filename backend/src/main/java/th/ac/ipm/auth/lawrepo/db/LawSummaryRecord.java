package th.ac.ipm.auth.lawrepo.db;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "LawSummary": one row per section of the plain-language summary of a version (LawVersion 1–1..* LawSummary).
 *  Diagram: Summary_Id (PK), SummaryType, SummaryContent, summaryStatus, CreatedBy, ChangedAt, UpdatedAt, version_Id (FK).
 *  Added: sortOrder. summaryStatus follows the latest verification of the summary: Pending | Approved | NeedsRevision. */
@Document("law_summaries")
public class LawSummaryRecord {
    @Id public String id;                 // Summary_Id (UUID)
    public String summaryType;            // section title, e.g. "กฎหมายนี้เกี่ยวกับอะไร"
    public String summaryContent;
    public String summaryStatus;
    public String createdBy;
    public String changedAt;
    public String updatedAt;
    @Indexed public String versionId;
    public int sortOrder;                 // added
}
