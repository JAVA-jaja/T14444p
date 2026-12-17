package th.ac.ipm.auth.plantcheck.db;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** Read-only projection of table "law_versions" from ระบบคลังกฎหมายและมาตรฐาน. */
@Entity
@Table(
        name = "law_versions",
        indexes = @Index(name = "idx_law_versions_law_id", columnList = "lawId")
)
public class LawVersionEntity {
    @Id @JsonProperty("_id") public String id;
    public String lawId;
    public String versionNumber;
    public String versionStatus;
    @Column(columnDefinition = "TEXT") public String sourceUrl;
    public String publishedDate;
    public String effectiveDate;
    @Column(columnDefinition = "TEXT") public String changeNote;
    public String createdAt;
    public String updatedAt;
    @Column(columnDefinition = "TEXT") public String fullText;
}
