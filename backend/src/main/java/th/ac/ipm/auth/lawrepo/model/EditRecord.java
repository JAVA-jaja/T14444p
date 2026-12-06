package th.ac.ipm.auth.lawrepo.model;

/** Edit history (3.3): who, when, type of edit and what changed. Written by the server on every change.
 *  Stored in table RevisionHistory. */
public class EditRecord {
    public String id; // E1, … (display code)
    public String lawId; // law code
    public Integer versionNo;
    public String editedBy;
    public String editedAt;
    public String type;
    public String detail;
    public String before;
    public String after;
}
