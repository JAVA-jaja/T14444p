package th.ac.ipm.auth.plantcheck.model;

import java.util.ArrayList;
import java.util.List;

/** One version of a requirement. Holds everything used for checking. A published version is never changed;
 *  changes go into the single draft version (status "draft"). Dates are ISO strings: effectiveFrom = yyyy-MM-dd. */
public class RequirementVersion {
    @com.fasterxml.jackson.annotation.JsonIgnore public String uuid; // RuleVersionId
    /** References as stored for this version (copies), filled by RuleStore. */
    @com.fasterxml.jackson.annotation.JsonIgnore public List<LegalReference> referenceCopies;
    public int no;
    public String status; // draft | reviewed | published
    public String title;
    public String jurisdiction; // TH | DEST
    public String permit; // required | conditional | not_required
    public boolean checksVarietyStatus;
    public String conditions;
    /** Plain-language summary for farmers, one point per line ("" = none). Written by an Admin, reviewed and published with the version. */
    public String plainSummary = "";
    public List<Applicability> applicability = new ArrayList<>();
    public List<RequiredDocument> documents = new ArrayList<>();
    public List<String> referenceIds = new ArrayList<>();
    public String effectiveFrom = "";
    public String note = "";
    public String createdAt;
    public String createdBy;
    public String publishedAt;
    public String publishedBy;
    public String endsOn; // last day this version is used (null = no end date). Set on the published version in use; its content stays unchanged
    public String endNote; // why it ends
    public String endedAt; // when and by whom the end date was set
    public String endedBy;
    public String lawsReviewedAt; // last time an Admin confirmed the cited laws' changes do not affect this version
    public String lawsReviewedBy;
}
