package th.ac.ipm.auth.lawrepo.db;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "VerificationHistory". Diagram: Verification_Id (PK), TargetType, VerificationResult, VerificationNote, VerifiedBy,
 *  VerifiedAt, Law_Id (FK), Version_Id (FK), Summary_Id (FK). A summary is verified as a whole: Summary_Id points to its
 *  first section. Added: verificationNo (display code V1). */
@Document("verification_history")
public class VerificationHistory {
    @Id public String id;                 // Verification_Id (UUID)
    public String targetType;             // Law | LawVersion | LawSummary
    public String verificationResult;     // Approved | NeedsRevision
    public String verificationNote;
    public String verifiedBy;
    public String verifiedAt;
    @Indexed public String lawId;
    public String versionId;
    public String summaryId;
    @Indexed(unique = true) public int verificationNo; // added
}
