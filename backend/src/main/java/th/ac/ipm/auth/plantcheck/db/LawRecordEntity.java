package th.ac.ipm.auth.plantcheck.db;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Read-only projection of table "laws" from ระบบคลังกฎหมายและมาตรฐาน. */
@Entity
@Table(name = "laws")
public class LawRecordEntity {
    @Id @JsonProperty("_id") public String id;
    public Integer lawNo;
    @Column(columnDefinition = "TEXT") public String lawName;
    public String status;
    @Column(columnDefinition = "TEXT") public String source;
    public String updatedAt;
}
