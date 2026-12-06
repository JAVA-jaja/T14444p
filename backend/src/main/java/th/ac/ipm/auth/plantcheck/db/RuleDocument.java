package th.ac.ipm.auth.plantcheck.db;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "RuleDocument" (RuleVersion ↔ RequiredDocument). Diagram: RuleDocument_Id (PK), ConditionNote, IsMandatory, RuleVersionId (FK).
 *  Added: documentId (FK of the RequiredDocument 1–0..* RuleDocument line), sortOrder (U10 keeps the order). */
@Document("rule_documents")
public class RuleDocument {
    @Id public String id;                // RuleDocument_Id (UUID)
    public String conditionNote;
    public boolean isMandatory = true;
    @Indexed public String ruleVersionId;
    public String documentId;            // added FK → RequiredDocument
    public int sortOrder;                // added
}
