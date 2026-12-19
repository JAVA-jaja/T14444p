package th.ac.ipm.auth.plantcheck.model;

import java.util.Map;

/** U5: a saved check as the web page reads it. Stored by service/CheckStore in tables CheckRecord, CheckResult and
 *  RequirementResult; the requirement details are read back from the published rule versions, which never change. */
public class SavedCheck {
    public String id; // Check_Id
    public String ownerId;
    public String savedAt;
    public Map<String, Object> result;
}
