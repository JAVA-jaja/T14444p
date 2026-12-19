package th.ac.ipm.auth.plantcheck.service;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import th.ac.ipm.auth.plantcheck.service.LawReader.LawState;
import th.ac.ipm.auth.plantcheck.model.LegalReference;
import th.ac.ipm.auth.plantcheck.model.Requirement;
import th.ac.ipm.auth.plantcheck.model.RequirementVersion;

/** A cited law changed in ระบบคลังกฎหมายและมาตรฐาน after a requirement version was published: the Admin must check
 *  whether the requirement is still right (publish a new version, or confirm it is not affected).
 *  Watched: the published version in use (else the newest published one, waiting for its date; none after its use has ended). Its law references
 *  (the copies kept with the version) are compared with each law's newest version and status. */
public final class LawChangeAlerts {
    public static final String REPEALED = "ยกเลิกแล้ว";
    public static final String NEW_VERSION = "new_version", EDITED = "edited", REPEALED_KIND = "repealed", MISSING = "missing";

    private LawChangeAlerts() { }

    public static Optional<RequirementVersion> watched(Requirement r) {
        return RequirementRules.effectiveVersion(r)
                .or(() -> r.versions.stream().filter(v -> "published".equals(v.status)).reduce((a, b) -> b)
                        .filter(v -> !"ended".equals(RequirementRules.versionState(r, v))));
    }

    public static List<Map<String, Object>> of(Requirement r, Map<String, LawState> laws) {
        return watched(r).map(v -> of(v, laws)).orElseGet(List::of);
    }

    public static List<Map<String, Object>> of(RequirementVersion v, Map<String, LawState> laws) {
        String since = later(v.publishedAt, v.lawsReviewedAt);
        List<Map<String, Object>> out = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        List<LegalReference> refs = v.referenceCopies == null ? List.of() : v.referenceCopies;
        for (LegalReference ref : refs) {
            if (!"law".equals(ref.kind) || ref.lawId == null || !seen.add(ref.lawId)) continue;
            LawState law = laws.get(ref.lawId);
            if (law == null) {
                out.add(alert(ref.lawId, ref.title, MISSING, null, null, null, "ไม่พบกฎหมายนี้ในคลังกฎหมายแล้ว"));
            } else if (REPEALED.equals(law.status()) && after(law.updatedAt(), since)) {
                out.add(alert(law.code(), law.name(), REPEALED_KIND, null, null, law.updatedAt(), "กฎหมายนี้ถูกบันทึกว่ายกเลิกแล้ว"));
            } else if (after(law.latestAddedAt(), since)) {
                out.add(alert(law.code(), law.name(), NEW_VERSION, law.latestNo(), law.latestEffectiveOn(), law.latestAddedAt(),
                        "คลังกฎหมายมีฉบับที่ " + law.latestNo() + " ซึ่งเพิ่มหลังจากเผยแพร่ข้อกำหนดนี้"));
            } else if (after(law.latestUpdatedAt(), since)) {
                out.add(alert(law.code(), law.name(), EDITED, law.latestNo(), law.latestEffectiveOn(), law.latestUpdatedAt(),
                        "ข้อมูลฉบับที่ " + law.latestNo() + " ในคลังกฎหมายถูกแก้ไขหลังจากเผยแพร่ข้อกำหนดนี้"));
            }
        }
        return out;
    }

    private static Map<String, Object> alert(String lawId, String lawName, String kind, Integer versionNo, String effectiveOn, String changedAt, String message) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("lawId", lawId); m.put("lawName", lawName); m.put("kind", kind); m.put("versionNo", versionNo);
        m.put("effectiveOn", effectiveOn); m.put("changedAt", changedAt); m.put("message", message);
        return m;
    }

    static String later(String a, String b) { return a == null ? b : b == null ? a : after(b, a) ? b : a; }

    /** a is later than b (timestamps with offset, e.g. 2026-12-06T05:13:13+07:00). Unknown a = no; unknown b = yes. */
    static boolean after(String a, String b) {
        if (a == null || a.isBlank()) return false;
        if (b == null || b.isBlank()) return true;
        try {
            return OffsetDateTime.parse(a).isAfter(OffsetDateTime.parse(b));
        } catch (DateTimeParseException e) {
            return a.compareTo(b) > 0;
        }
    }
}
