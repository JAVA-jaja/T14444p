package th.ac.ipm.auth.plantcheck.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import th.ac.ipm.auth.plantcheck.model.Requirement;
import th.ac.ipm.auth.plantcheck.model.RequirementVersion;

/** Version rules (agreed in Phase 3). Same rules as the frontend demo (mocks/adminMockServer.js). */
public final class RequirementRules {
    public static final ZoneId ZONE = ZoneId.of("Asia/Bangkok");
    public static final List<String> ACTIVITIES = List.of("keep_seed", "exchange", "sell", "export");
    public static final List<String> PERMITS = List.of("required", "conditional", "not_required");
    public static final List<String> JURISDICTIONS = List.of("TH", "DEST");

    private RequirementRules() { }

    public static String today() { return LocalDate.now(ZONE).toString(); }
    public static String now() { return OffsetDateTime.now(ZONE).truncatedTo(ChronoUnit.SECONDS).toString(); }
    static boolean blank(String s) { return s == null || s.isBlank(); }

    /** The latest published version whose effective date has arrived, ended or not. */
    public static Optional<RequirementVersion> currentVersion(Requirement r, String on) {
        return r.versions.stream()
                .filter(v -> "published".equals(v.status) && !blank(v.effectiveFrom) && v.effectiveFrom.compareTo(on) <= 0)
                .max(Comparator.comparingInt(v -> v.no));
    }
    /** The end date set by the Admin has passed (the end date itself is still a day of use). */
    public static boolean ended(RequirementVersion v, String on) { return !blank(v.endsOn) && v.endsOn.compareTo(on) < 0; }

    /** The version used for checking: the current version, unless its use has ended. An older version never comes back. */
    public static Optional<RequirementVersion> effectiveVersion(Requirement r, String on) { return currentVersion(r, on).filter(v -> !ended(v, on)); }
    public static Optional<RequirementVersion> effectiveVersion(Requirement r) { return effectiveVersion(r, today()); }

    /** Status of a rule version (RuleVersion.status): draft → reviewed (Admin confirmed the review) → published. */
    public static final String DRAFT = "draft", REVIEWED = "reviewed", PUBLISHED = "published";

    /** A version not yet published (draft or reviewed): the single version an Admin works on. */
    public static boolean unpublished(RequirementVersion v) { return DRAFT.equals(v.status) || REVIEWED.equals(v.status); }

    public static Optional<RequirementVersion> draftOf(Requirement r) {
        return r.versions.stream().filter(RequirementRules::unpublished).findFirst();
    }
    public static RequirementVersion latestOf(Requirement r) {
        return r.versions.stream().max(Comparator.comparingInt(v -> v.no)).orElseThrow();
    }
    public static boolean hasPublished(Requirement r) { return r.versions.stream().anyMatch(v -> "published".equals(v.status)); }

    /** draft | reviewed | scheduled | in_use | ended | superseded */
    public static String versionState(Requirement r, RequirementVersion v) {
        if (DRAFT.equals(v.status)) return "draft";
        if (REVIEWED.equals(v.status)) return "reviewed";
        String on = today();
        if (v.effectiveFrom.compareTo(on) > 0) return "scheduled";
        if (!currentVersion(r, on).map(e -> e.no == v.no).orElse(false)) return "superseded";
        return ended(v, on) ? "ended" : "in_use";
    }
    /** active | scheduled | ended | unpublished */
    public static String requirementState(Requirement r) {
        if (effectiveVersion(r).isPresent()) return "active";
        if (r.versions.stream().anyMatch(v -> "scheduled".equals(versionState(r, v)))) return "scheduled";
        return hasPublished(r) ? "ended" : "unpublished";
    }

    public record PublishCheck(List<String> errors, List<String> warnings) { }

    /** What must be true before a draft can be published: errors block publishing, warnings do not. */
    public static PublishCheck publishCheck(RequirementVersion v) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        if (blank(v.title)) errors.add("ยังไม่มีชื่อข้อกำหนด");
        if (blank(v.conditions)) errors.add("ยังไม่มีรายละเอียดเงื่อนไข");
        if (v.applicability == null || v.applicability.isEmpty()) errors.add("ยังไม่ได้กำหนดชนิดพืชและกิจกรรมที่ข้อกำหนดนี้ใช้");
        if (blank(v.effectiveFrom)) errors.add("ยังไม่ได้กำหนดวันที่มีผลบังคับใช้");
        if (v.documents == null || v.documents.isEmpty()) warnings.add("ยังไม่มีรายการเอกสารที่ต้องเตรียม เกษตรกรจะเห็นข้อความว่าไม่มีข้อมูลเอกสาร");
        if (v.referenceIds == null || v.referenceIds.isEmpty()) warnings.add("ยังไม่มีแหล่งอ้างอิงกฎหมาย เกษตรกรจะเห็นข้อความว่าไม่มีข้อมูลแหล่งอ้างอิง");
        if (!blank(v.effectiveFrom) && v.effectiveFrom.compareTo(today()) < 0) warnings.add("วันที่มีผลบังคับใช้เป็นวันที่ผ่านมาแล้ว ฉบับนี้จะถูกใช้ตรวจสอบทันทีหลังเผยแพร่");
        return new PublishCheck(errors, warnings);
    }
}
