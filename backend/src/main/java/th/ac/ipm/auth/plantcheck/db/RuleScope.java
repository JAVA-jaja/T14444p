package th.ac.ipm.auth.plantcheck.db;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "RuleScope": one row per plant × activity × (country) × (variety).
 *  Diagram: Scope_Id (PK), ActivityType, JurisdictionType, RuleVersionId (FK), Plant_Id (FK), CountryId (FK).
 *  Added: varietyId (variety-specific rules, U2), rowNo (which applicability row on the U9 screen it came from). */
@Document("rule_scopes")
public class RuleScope {
    @Id public String id;                // Scope_Id (UUID)
    public String activityType;          // keep_seed | exchange | sell | export
    public String jurisdictionType;      // TH | DEST
    @Indexed public String ruleVersionId;
    public String plantId;
    public String countryId;             // DEST only
    public String varietyId;             // added (null = every variety)
    public int rowNo;                    // added
}
