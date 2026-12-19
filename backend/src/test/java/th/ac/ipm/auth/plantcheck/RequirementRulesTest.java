package th.ac.ipm.auth.plantcheck;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import th.ac.ipm.auth.plantcheck.model.Applicability;
import th.ac.ipm.auth.plantcheck.model.RequiredDocument;
import th.ac.ipm.auth.plantcheck.model.Requirement;
import th.ac.ipm.auth.plantcheck.model.RequirementVersion;
import th.ac.ipm.auth.plantcheck.service.RequirementRules;

/** Version rules agreed in Phase 3. */
class RequirementRulesTest {
    static final String TODAY = RequirementRules.today();
    static String days(int n) { return LocalDate.parse(TODAY).plusDays(n).toString(); }

    static RequirementVersion v(int no, String status, String effectiveFrom) {
        RequirementVersion v = new RequirementVersion();
        v.no = no; v.status = status; v.effectiveFrom = effectiveFrom; v.title = "t"; v.conditions = "c";
        Applicability a = new Applicability();
        a.plantId = "PLT-000123"; a.activities = List.of("sell");
        v.applicability = new ArrayList<>(List.of(a));
        v.documents = new ArrayList<>(List.of(new RequiredDocument("doc", "")));
        v.referenceIds = new ArrayList<>(List.of("REF-1"));
        return v;
    }
    static Requirement req(RequirementVersion... vs) { Requirement r = new Requirement(); r.id = "R1"; r.versions = new ArrayList<>(List.of(vs)); return r; }

    @Test void usesLatestPublishedVersionWhoseDateHasArrived() {
        Requirement r = req(v(1, "published", days(-30)), v(2, "published", days(-1)), v(3, "published", days(10)), v(4, "draft", ""));
        assertEquals(2, RequirementRules.effectiveVersion(r).orElseThrow().no);
        assertEquals("superseded", RequirementRules.versionState(r, r.versions.get(0)));
        assertEquals("in_use", RequirementRules.versionState(r, r.versions.get(1)));
        assertEquals("scheduled", RequirementRules.versionState(r, r.versions.get(2)));
        assertEquals("draft", RequirementRules.versionState(r, r.versions.get(3)));
        assertEquals("active", RequirementRules.requirementState(r));
    }

    @Test void anEndedVersionIsNotUsedAndAnOlderOneDoesNotComeBack() {
        Requirement r = req(v(1, "published", days(-30)), v(2, "published", days(-10)));
        RequirementVersion v2 = r.versions.get(1);
        v2.endsOn = TODAY;
        assertEquals(2, RequirementRules.effectiveVersion(r).orElseThrow().no, "the end date is still a day of use");
        assertEquals("in_use", RequirementRules.versionState(r, v2));
        v2.endsOn = days(-1);
        assertTrue(RequirementRules.effectiveVersion(r).isEmpty());
        assertEquals("ended", RequirementRules.versionState(r, v2));
        assertEquals("superseded", RequirementRules.versionState(r, r.versions.get(0)));
        assertEquals("ended", RequirementRules.requirementState(r));
        assertTrue(th.ac.ipm.auth.plantcheck.service.LawChangeAlerts.watched(r).isEmpty(), "no law alerts for a requirement nobody uses");
        r.versions.add(v(3, "published", days(5)));
        assertEquals("scheduled", RequirementRules.requirementState(r));
        r.versions.get(2).effectiveFrom = TODAY;
        assertEquals(3, RequirementRules.effectiveVersion(r).orElseThrow().no, "a new version starts the requirement again");
    }

    @Test void requirementStates() {
        assertEquals("scheduled", RequirementRules.requirementState(req(v(1, "published", days(5)))));
        assertEquals("unpublished", RequirementRules.requirementState(req(v(1, "draft", ""))));
        assertTrue(RequirementRules.effectiveVersion(req(v(1, "draft", days(-5)))).isEmpty(), "a draft is never used for checking");
    }

    @Test void publishCheckBlocksMissingFieldsAndWarnsOnMissingDocsAndReferences() {
        RequirementVersion ok = v(1, "draft", days(1));
        assertTrue(RequirementRules.publishCheck(ok).errors().isEmpty());
        assertTrue(RequirementRules.publishCheck(ok).warnings().isEmpty());

        RequirementVersion bad = v(1, "draft", "");
        bad.title = " "; bad.conditions = null; bad.applicability = new ArrayList<>();
        assertEquals(4, RequirementRules.publishCheck(bad).errors().size());

        RequirementVersion warn = v(1, "draft", days(-1));
        warn.documents = new ArrayList<>(); warn.referenceIds = new ArrayList<>();
        var check = RequirementRules.publishCheck(warn);
        assertTrue(check.errors().isEmpty());
        assertEquals(3, check.warnings().size()); // no documents, no references, date in the past
    }
}
