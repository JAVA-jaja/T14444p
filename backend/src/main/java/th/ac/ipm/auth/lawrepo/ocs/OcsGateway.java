package th.ac.ipm.auth.lawrepo.ocs;

/** Raw calls to the law database of สำนักงานคณะกรรมการกฤษฎีกา (OCS). Returns the JSON text as the site sends it;
 *  {@link OcsParser} reads it. Throws {@link OcsUnavailableException} when the site cannot be reached or answers with an error.
 *  An interface so tests can use a fake instead of the real site. */
public interface OcsGateway {
    /** Search Acts and Emergency Decrees (current and not yet in force) by words in the name. */
    String search(String words, int page, int perPage);

    /** Full text of one law version (timelineId = encTimelineID from the search result). */
    String document(String timelineId);

    class OcsUnavailableException extends RuntimeException {
        public OcsUnavailableException(String message, Throwable cause) { super(message, cause); }
    }
}
