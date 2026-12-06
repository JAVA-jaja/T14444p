package th.ac.ipm.auth.plantcheck.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.List;

/** A requirement (ข้อกำหนด) with all of its versions, as the services and the web page work with it.
 *  Stored by service/RuleStore in the tables of the database diagram (rules, rule_versions, rule_scopes, …). */
public class Requirement {
    public String id; // R1, R2, … (display code; the database key is uuid)
    public String code; // PR-001, …
    public List<RequirementVersion> versions = new ArrayList<>();
    @JsonIgnore public String uuid; // Rule_Id
    /** Optimistic locking: a save based on an old copy fails (409) instead of overwriting someone else's change. */
    @JsonIgnore public Long rev;
}
