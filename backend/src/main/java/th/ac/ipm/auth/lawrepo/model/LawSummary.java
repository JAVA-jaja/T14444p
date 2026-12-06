package th.ac.ipm.auth.lawrepo.model;

import java.util.List;

/** Plain-language summary of one version of a law (sections: title + body). Stored as one LawSummary row per section. */
public class LawSummary {
    public String lawId; // law code
    public int versionNo;
    public String updatedAt;
    public List<Section> sections;

    public record Section(String title, String body) { }
}
