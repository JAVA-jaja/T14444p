package th.ac.ipm.auth.lawrepo.model;

/** One verification result (3.6): main data, a version or a summary — who checked, when, result and note.
 *  Stored in table VerificationHistory. */
public class Verification {
    public String id; // V1, … (display code)
    public String lawId; // law code
    public String target; // main | version | summary
    public Integer versionNo;
    public String result; // pass | fail
    public String note;
    public String verifiedBy;
    public String verifiedAt;
}
