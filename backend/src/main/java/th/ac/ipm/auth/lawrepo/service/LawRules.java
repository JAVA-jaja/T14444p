package th.ac.ipm.auth.lawrepo.service;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.regex.Pattern;

/** Fixed option lists from the scope document (same as frontend law-repository/config/lookups.js). */
public final class LawRules {
    public static final List<String> TYPES = List.of("พระราชบัญญัติ", "กฎกระทรวง", "ประกาศ", "มาตรฐาน GAP");
    public static final List<String> STATUSES = List.of("ใช้บังคับ", "ยังไม่มีผลใช้บังคับ", "ยกเลิกแล้ว");
    public static final List<String> PLANT_RELATIONS = List.of("ใช้บังคับกับพันธุ์พืชนี้", "เกี่ยวกับการขึ้นทะเบียนพันธุ์", "มาตรฐานการผลิตพืชนี้", "อ้างอิงทั่วไป");
    public static final List<String> TARGETS = List.of("main", "version", "summary");
    public static final List<String> RESULTS = List.of("pass", "fail");
    static final Pattern URL = Pattern.compile("^https?://\\S+\\.\\S+");
    static final Pattern DATE = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
    static final ZoneId ZONE = ZoneId.of("Asia/Bangkok");

    private LawRules() { }

    static String now() { return OffsetDateTime.now(ZONE).truncatedTo(ChronoUnit.SECONDS).toString(); }
    static String today() { return now().substring(0, 10); }
    static boolean blank(String s) { return s == null || s.isBlank(); }
    static String cut(String s, int n) { return s == null ? "" : s.length() <= n ? s : s.substring(0, n) + "…"; }
}
