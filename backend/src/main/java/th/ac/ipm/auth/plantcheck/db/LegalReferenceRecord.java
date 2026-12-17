package th.ac.ipm.auth.plantcheck.db;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** Table "LegalReference". */
@Entity
@Table(
        name = "legal_references",
        indexes = {
                @Index(name = "idx_legal_ref_version", columnList = "ruleVersionId"),
                @Index(name = "idx_legal_ref_code", columnList = "code")
        }
)
public class LegalReferenceRecord {
    @Id @JsonProperty("_id") public String id; // Reference_Id (UUID)
    @Column(columnDefinition = "TEXT") public String lawName;
    @Column(columnDefinition = "TEXT") public String section;
    @Column(columnDefinition = "TEXT") public String sourceUrl;
    public String plantId;
    public String ruleVersionId;
    public String lawId;
    public String code;
    public String kind;
    public String sourceCode;
    public int sortOrder;
}
