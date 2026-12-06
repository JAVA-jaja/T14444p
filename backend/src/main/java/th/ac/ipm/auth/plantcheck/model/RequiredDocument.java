package th.ac.ipm.auth.plantcheck.model;

/** U10: a document the farmer must prepare. name = RequiredDocument.documentName, note = RuleDocument.conditionNote,
 *  mandatory = RuleDocument.isMandatory (per requirement), issuingAgency = RequiredDocument.issuingAgency (per document). */
public class RequiredDocument {
    public String name;
    public String note;
    public boolean mandatory = true;
    public String issuingAgency = "";

    public RequiredDocument() { }
    public RequiredDocument(String name, String note) { this.name = name; this.note = note; }
    public RequiredDocument(String name, String note, boolean mandatory, String issuingAgency) {
        this(name, note); this.mandatory = mandatory; this.issuingAgency = issuingAgency == null ? "" : issuingAgency;
    }
}
