package th.ac.ipm.auth.lawrepo.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.List;

/** A law or standard (3.1) with its versions (3.2), topics (3.8) and plant links by plantId (3.8), as the services and the
 *  web page work with it. Stored by store/LawTable in tables Law, LawVersion, LawTopic and LawPlant. */
public class Law {
    public String id; // L1, L2, … (display code; the database key is uuid)
    public String name;
    public String type; // พระราชบัญญัติ | กฎกระทรวง | ประกาศ | มาตรฐาน GAP
    public String status; // ใช้บังคับ | ยังไม่มีผลใช้บังคับ | ยกเลิกแล้ว
    public String source;
    public String sourceUrl; // stored with the current version (LawVersion.SourceUrl)
    public String description;
    public List<String> topicIds = new ArrayList<>(); // topic codes T1, …
    public List<PlantLink> plants = new ArrayList<>();
    public String createdBy;
    public String createdAt;
    public String updatedAt;
    public List<LawVersion> versions = new ArrayList<>();
    @JsonIgnore public String uuid; // law_Id
    /** Optimistic locking (409 instead of overwriting someone else's change). */
    @JsonIgnore public Long rev;
}
