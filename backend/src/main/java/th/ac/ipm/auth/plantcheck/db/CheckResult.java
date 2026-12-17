package th.ac.ipm.auth.plantcheck.db;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import th.ac.ipm.auth.platform.jpa.ObjectMapJsonConverter;
import th.ac.ipm.auth.platform.jpa.StringListJsonConverter;

import java.util.List;
import java.util.Map;

/** Table "CheckResult". */
@Entity
@Table(name = "check_results")
public class CheckResult {
    @Id public String id;                // Result_Id (UUID)
    public String overallStatus;         // required | conditional | not_required | none
    @Column(columnDefinition = "TEXT") public String summary;
    public String generatedAt;

    @Convert(converter = StringListJsonConverter.class)
    @Column(columnDefinition = "TEXT")
    public List<String> warnings;

    @Convert(converter = ObjectMapJsonConverter.class)
    @Column(columnDefinition = "TEXT")
    public Map<String, Object> varietyStatus;
}
