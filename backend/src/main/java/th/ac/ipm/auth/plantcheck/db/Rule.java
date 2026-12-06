package th.ac.ipm.auth.plantcheck.db;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "Rule (ข้อกำหนด)" of the combined database diagram.
 *  Diagram: Rule_Id (PK), RuleName, Description, RuleVersionId (FK).
 *  Added (needed by the screens, not in the diagram): ruleNo (display code R1 / PR-001), rev (optimistic locking). */
@Document("rules")
public class Rule {
    @Id public String id;                // Rule_Id (UUID)
    public String ruleName;              // RuleName — title of the version in use (or the first draft)
    public String description;           // Description — conditions of that version
    public String ruleVersionId;         // RuleVersionId — the version in use / latest published (null = never published)
    @Indexed(unique = true) public int ruleNo; // added: R{ruleNo} / PR-{ruleNo}
    @Version public Long rev;            // added
}
