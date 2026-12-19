package th.ac.ipm.auth.plantcheck.db;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "LegalReference". Diagram: Reference_Id (PK), lawName, section, sourceUrl, Plant_Id (FK), RuleVersionId (FK), law_Id (FK).
 *  Two kinds of rows:
 *  - list rows (ruleVersionId = null): the reference list Admin manages on U11, display code REF-n;
 *  - version rows (ruleVersionId set): a copy for one rule version, so a published version never changes when the list is edited.
 *  Added: code (REF-n), kind (law | external), sourceCode (list row a version row was copied from), sortOrder. */
@Document("legal_references")
public class LegalReferenceRecord {
    @Id public String id;                // Reference_Id (UUID)
    public String lawName;               // title shown to the user
    public String section;
    public String sourceUrl;
    public String plantId;
    @Indexed public String ruleVersionId;
    public String lawId;                 // law code of ระบบคลังกฎหมายและมาตรฐาน (L1, …)
    @Indexed public String code;         // added
    public String kind;                  // added
    public String sourceCode;            // added
    public int sortOrder;                // added
}
