package th.ac.ipm.auth.plantcheck.db;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "RequiredDocument": one row per document name, shared by every rule version that needs it.
 *  Diagram: Document_Id (PK), DocumentName, Description, issuingAgency, RuleDocument_Id.
 *  RuleDocument_Id is not stored: one document is used by many RuleDocument rows (the line is RequiredDocument 1–0..* RuleDocument),
 *  so the link is RuleDocument.documentId. (Java name differs from the table only to avoid a clash with model.RequiredDocument.) */
@Document("required_documents")
public class RequiredDocumentRecord {
    @Id public String id;                // Document_Id (UUID)
    @Indexed(unique = true) public String documentName;
    public String description;
    public String issuingAgency;
    /** Added (not in the diagram yet): link to the issuing agency's own page for this document's form (a .go.th address). */
    public String formUrl;
}
