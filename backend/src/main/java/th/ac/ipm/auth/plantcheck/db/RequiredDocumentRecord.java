package th.ac.ipm.auth.plantcheck.db;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Table "RequiredDocument": one row per document name, shared by every rule version that needs it. */
@Entity
@Table(name = "required_documents")
public class RequiredDocumentRecord {
    @Id @JsonProperty("_id") public String id; // Document_Id (UUID)
    @Column(unique = true, columnDefinition = "TEXT") public String documentName;
    @Column(columnDefinition = "TEXT") public String description;
    @Column(columnDefinition = "TEXT") public String issuingAgency;
    @Column(columnDefinition = "TEXT") public String formUrl;
}
