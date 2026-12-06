package th.ac.ipm.auth.plantcheck;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import th.ac.ipm.auth.plantcheck.service.LawReader.LawState;
import th.ac.ipm.auth.plantcheck.model.LegalReference;
import th.ac.ipm.auth.plantcheck.model.Requirement;
import th.ac.ipm.auth.plantcheck.model.RequirementVersion;
import th.ac.ipm.auth.plantcheck.service.LawChangeAlerts;

/** A cited law that changed after publishing flags the version in use; confirming the review clears it. */
class LawChangeAlertsTest {
    static final String PUBLISHED = "2026-12-06T05:35:09+07:00";

    static LegalReference law(String id, String lawId) {
        LegalReference r = new LegalReference(); r.id = id; r.kind = "law"; r.title = "พ.ร.บ. " + lawId; r.lawId = lawId; return r;
    }
    static LawState state(String code, String status, String updatedAt, int no, String addedAt) {
        return new LawState(code, "พ.ร.บ. " + code, status, updatedAt, no, addedAt, "2027-01-01", addedAt);
    }
    static Requirement requirement(LegalReference... refs) {
        RequirementVersion v = new RequirementVersion();
        v.no = 1; v.status = "published"; v.effectiveFrom = "1999-11-26"; v.publishedAt = PUBLISHED;
        v.referenceCopies = List.of(refs);
        Requirement r = new Requirement(); r.id = "R1"; r.code = "PR-001"; r.versions = new ArrayList<>(List.of(v));
        return r;
    }

    @Test void noAlertWhenTheLawsAreUnchangedSincePublishing() {
        var r = requirement(law("REF-1", "L9"));
        assertTrue(LawChangeAlerts.of(r, Map.of("L9", state("L9", "ใช้บังคับ", "2026-12-06T04:24:28+07:00", 1, "2026-12-06T04:24:28+07:00"))).isEmpty());
    }

    @Test void newVersionRepealedAndMissingLawsAreFlagged() {
        var external = new LegalReference(); external.id = "REF-6"; external.kind = "external"; external.title = "PDF";
        var r = requirement(law("REF-1", "L9"), law("REF-2", "L10"), law("REF-3", "L10"), law("REF-4", "L99"), external);
        var alerts = LawChangeAlerts.of(r, Map.of(
                "L9", state("L9", "ใช้บังคับ", "2027-02-01T10:00:00+07:00", 2, "2027-02-01T10:00:00+07:00"),
                "L10", state("L10", "ยกเลิกแล้ว", "2027-03-01T10:00:00+07:00", 1, "2026-12-06T05:13:13+07:00")));
        assertEquals(List.of("new_version", "repealed", "missing"), alerts.stream().map(a -> a.get("kind")).toList(), "one alert per law, external links ignored");
        assertEquals(2, alerts.get(0).get("versionNo"));
    }

    @Test void confirmingTheReviewClearsTheAlertUntilTheLawChangesAgain() {
        var r = requirement(law("REF-1", "L9"));
        var changed = Map.of("L9", state("L9", "ใช้บังคับ", "2027-02-01T10:00:00+07:00", 2, "2027-02-01T10:00:00+07:00"));
        assertEquals(1, LawChangeAlerts.of(r, changed).size());
        r.versions.get(0).lawsReviewedAt = "2027-02-02T09:00:00+07:00";
        assertTrue(LawChangeAlerts.of(r, changed).isEmpty());
        var again = Map.of("L9", state("L9", "ใช้บังคับ", "2027-05-01T10:00:00+07:00", 3, "2027-05-01T10:00:00+07:00"));
        assertEquals(1, LawChangeAlerts.of(r, again).size());
    }

    @Test void anEditedVersionIsFlaggedToo() {
        var r = requirement(law("REF-1", "L9"));
        var edited = Map.of("L9", new LawState("L9", "พ.ร.บ. L9", "ใช้บังคับ", "2026-12-06T04:24:28+07:00", 1,
                "2026-12-06T04:24:28+07:00", "1999-11-26", "2027-02-01T10:00:00+07:00"));
        assertEquals(List.of("edited"), LawChangeAlerts.of(r, edited).stream().map(a -> a.get("kind")).toList());
    }

    @Test void draftsAreNotWatched() {
        var r = requirement(law("REF-1", "L9"));
        r.versions.get(0).status = "draft";
        assertTrue(LawChangeAlerts.of(r, Map.of()).isEmpty());
    }
}
