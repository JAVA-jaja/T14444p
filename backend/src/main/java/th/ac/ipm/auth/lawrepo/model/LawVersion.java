package th.ac.ipm.auth.lawrepo.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

/** One version of a law: full text, announcement and effective dates (yyyy-MM-dd), link to the previous version. */
public class LawVersion {
    public int no;
    public String publishedOn;
    public String effectiveOn;
    public Integer previousNo;
    public String changeNote;
    public String content;
    public String updatedAt;
    @JsonIgnore public String uuid; // Version_Id
}
