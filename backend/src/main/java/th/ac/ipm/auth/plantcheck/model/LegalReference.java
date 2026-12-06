package th.ac.ipm.auth.plantcheck.model;

/** U11: a legal reference. kind "law" = a law in ระบบคลังกฎหมายและมาตรฐาน (lawId); kind "external" = title + link.
 *  Stored in table LegalReference (db/LegalReferenceRecord). */
public class LegalReference {
    public String id; // REF-1, … (display code)
    public String kind;
    public String title;
    public String lawId;
    public String url;
    public String section; // มาตราหรือข้อที่เกี่ยวข้อง (LegalReference.section), may be empty
}
