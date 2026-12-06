package th.ac.ipm.auth.lawrepo.service;

import static th.ac.ipm.auth.lawrepo.service.LawRules.blank;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.lawrepo.model.Law;
import th.ac.ipm.auth.lawrepo.ocs.OcsGateway;
import th.ac.ipm.auth.lawrepo.ocs.OcsParser;
import th.ac.ipm.auth.lawrepo.store.LawTable;

/** Import of real laws from the law database of สำนักงานคณะกรรมการกฤษฎีกา (searchlaw.ocs.go.th), Admin only.
 *  1. search by name → 2. preview the full text → 3. import as a new law, or as a new version of a law already in the repository.
 *  The text is fetched again on import (what the browser sent is not trusted). An imported law goes through the normal
 *  verification (3.6) before anyone relies on it; plant links, topics and summaries are still added by an Admin. */
@Service
public class LawImportService {
    public static final String SOURCE = "สำนักงานคณะกรรมการกฤษฎีกา (searchlaw.ocs.go.th)";
    public static final String DOC_URL = "https://searchlaw.ocs.go.th/council-of-state/#/public/doc/";
    private static final Pattern TIMELINE_ID = Pattern.compile("^[A-Za-z0-9+/=_-]{8,120}$");
    private static final int PER_PAGE = 10;

    public record SearchItem(String timelineId, String lawCode, String name, String publishedOn, String state, String snippet,
                             String sourceUrl, String existingLawId, List<SubItem> regulations) { }
    /** A law issued under the found law (กฎกระทรวง …), imported the same way by its timelineId. */
    public record SubItem(String timelineId, String kind, String name, String publishedOn, String state, String sourceUrl, String existingLawId) { }
    public record SearchResult(int total, int page, int pages, List<SearchItem> items) { }
    public record Preview(String timelineId, String lawCode, String versionCode, String name, String nameEn, String state,
                          String suggestedType, String suggestedStatus, String publishedOn, String effectiveOn, int sectionCount,
                          String content, String source, String sourceUrl, String existingLawId,
                          List<HistoryItem> history, List<String> gazette) { }
    /** One version in the law's amendment history at OCS; current = the version being previewed. */
    public record HistoryItem(String timelineId, String versionCode, String date, String state, boolean current, String sourceUrl) { }
    /** lawId empty = new law; otherwise a new version of that law. type and status are used only for a new law.
     *  withHistory (new law only): the earlier versions in the OCS history are imported first, oldest first, so the law
     *  keeps its amendment history as versions 1, 2, … and the previewed version is the latest. */
    public record ImportInput(String timelineId, String type, String status, String description, String lawId, String changeNote,
                              Boolean withHistory) {
        public ImportInput(String timelineId, String type, String status, String description, String lawId, String changeNote) {
            this(timelineId, type, status, description, lawId, changeNote, null);
        }
    }

    private final OcsGateway ocs;
    private final LawService laws;
    private final LawTable table;

    public LawImportService(OcsGateway ocs, LawService laws, LawTable table) { this.ocs = ocs; this.laws = laws; this.table = table; }

    private static ResponseStatusException error(HttpStatus s, String m) { return new ResponseStatusException(s, m); }

    public SearchResult search(String words, Integer page) {
        String q = words == null ? "" : words.trim().replaceAll("\\s+", " ");
        if (q.length() < 2) throw error(HttpStatus.BAD_REQUEST, "กรุณาพิมพ์ชื่อกฎหมายอย่างน้อย 2 ตัวอักษร");
        if (q.length() > 100) throw error(HttpStatus.BAD_REQUEST, "คำค้นยาวเกินไป (ไม่เกิน 100 ตัวอักษร)");
        int p = page == null || page < 1 ? 1 : Math.min(page, 50);
        OcsParser.Page r = call(() -> OcsParser.page(ocs.search(q, p, PER_PAGE)));
        List<Law> all = table.findAll();
        List<SearchItem> items = r.items().stream().map(h -> new SearchItem(h.timelineId(), h.lawCode(), h.name(), h.publishedOn(), h.state(),
                h.snippet(), DOC_URL + h.timelineId(), existing(all, h.name(), h.timelineId()),
                h.regulations().stream().map(s -> new SubItem(s.timelineId(), s.kind(), s.name(), s.publishedOn(), s.state(), DOC_URL + s.timelineId(),
                        existing(all, s.name(), s.timelineId()))).toList())).toList();
        return new SearchResult(r.total(), r.page(), r.pages(), items);
    }

    public Preview preview(String timelineId) {
        OcsParser.Document d = fetch(timelineId);
        return new Preview(d.timelineId(), d.lawCode(), d.versionCode(), d.name(), d.nameEn(), d.state(), suggestedType(d.name()),
                suggestedStatus(d.state()), d.publishedOn(), effectiveOn(d), d.sectionCount(), d.content(), SOURCE,
                DOC_URL + timelineId, existing(table.findAll(), d.name(), timelineId),
                d.timelines().stream().map(t -> new HistoryItem(t.timelineId(), t.versionCode(), t.date(), t.state(),
                        t.timelineId().equals(d.timelineId()), DOC_URL + t.timelineId())).toList(),
                d.gazette());
    }

    public Map<String, Object> importLaw(ImportInput in, String user) {
        if (in == null) throw error(HttpStatus.BAD_REQUEST, "ไม่มีข้อมูลที่จะนำเข้า");
        OcsParser.Document d = fetch(in.timelineId());
        if (blank(d.content())) throw error(HttpStatus.UNPROCESSABLE_ENTITY, "เอกสารนี้ไม่มีเนื้อหาให้นำเข้า (อาจมีเฉพาะไฟล์ PDF) กรุณาเพิ่มด้วยตนเอง");
        if (blank(d.publishedOn())) throw error(HttpStatus.UNPROCESSABLE_ENTITY, "เอกสารนี้ไม่มีวันที่ประกาศ กรุณาเพิ่มด้วยตนเอง");
        String url = DOC_URL + in.timelineId().trim();
        String note = blank(in.changeNote()) ? note(d) : in.changeNote().trim();
        LawService.VersionInput version = new LawService.VersionInput(d.publishedOn(), effectiveOn(d), d.content(), note);
        if (!blank(in.lawId())) {
            if (Boolean.TRUE.equals(in.withHistory()))
                throw error(HttpStatus.BAD_REQUEST, "นำเข้าประวัติการแก้ไขได้เฉพาะเมื่อเพิ่มเป็นกฎหมายใหม่");
            return laws.importVersion(in.lawId().trim(), version, url, user);
        }
        LawService.LawInput law = new LawService.LawInput(d.name(), in.type(), in.status(), SOURCE, url, in.description());
        String detail = "นำเข้า " + d.name() + " จากสำนักงานคณะกรรมการกฤษฎีกา (" + d.sectionCount() + " ส่วน)";
        if (!Boolean.TRUE.equals(in.withHistory())) return laws.importLaw(law, version, detail, user);

        // earlier versions first (oldest first); a version OCS keeps only as a PDF has no text and is left out, and said so
        int at = indexOf(d.timelines(), d.timelineId());
        List<OcsParser.Timeline> earlier = at < 0 ? List.of() : d.timelines().subList(0, at);
        List<String> skipped = new java.util.ArrayList<>();
        String lawId = null;
        for (OcsParser.Timeline t : earlier) {
            OcsParser.Document old = fetch(t.timelineId());
            if (blank(old.content()) || blank(old.publishedOn())) { skipped.add(code(old, t)); continue; }
            LawService.VersionInput v = new LawService.VersionInput(old.publishedOn(), effectiveOn(old), old.content(), note(old));
            if (lawId == null) {
                lawId = (String) laws.importLaw(new LawService.LawInput(d.name(), in.type(), in.status(), SOURCE, DOC_URL + t.timelineId(),
                        in.description()), v, detail + " พร้อมประวัติการแก้ไข", user).get("id");
            } else {
                laws.importVersion(lawId, v, DOC_URL + t.timelineId(), user);
            }
        }
        String last = skipped.isEmpty() ? note : note + " · ฉบับก่อนหน้าที่มีเฉพาะไฟล์ PDF จึงไม่ได้นำเข้า: " + String.join(", ", skipped);
        LawService.VersionInput current = new LawService.VersionInput(d.publishedOn(), effectiveOn(d), d.content(), last);
        return lawId == null ? laws.importLaw(law, current, detail, user) : laws.importVersion(lawId, current, url, user);
    }

    /** Change note of an imported version: its OCS code, the date it starts, the first Royal Gazette citation, when fetched. */
    private static String note(OcsParser.Document d) {
        StringBuilder b = new StringBuilder("นำเข้าจากสำนักงานคณะกรรมการกฤษฎีกา ฉบับรหัส ").append(code(d, null));
        int at = indexOf(d.timelines(), d.timelineId());
        if (at >= 0) b.append(" (ฉบับที่ ").append(at + 1).append(" จาก ").append(d.timelines().size()).append(" ในประวัติของกฎหมายนี้")
                .append(blank(d.timelines().get(at).date()) ? "" : ", เริ่มใช้ " + d.timelines().get(at).date()).append(")");
        if (!d.gazette().isEmpty()) b.append(" · ").append(d.gazette().get(0));
        return b.append(" (ดึงข้อมูลเมื่อ ").append(LawRules.today()).append(")").toString();
    }
    private static String code(OcsParser.Document d, OcsParser.Timeline t) {
        if (!blank(d.versionCode())) return d.versionCode();
        if (t != null && !blank(t.versionCode())) return t.versionCode();
        return d.lawCode();
    }
    private static int indexOf(List<OcsParser.Timeline> list, String timelineId) {
        for (int i = 0; i < list.size(); i++) if (list.get(i).timelineId().equals(timelineId)) return i;
        return -1;
    }

    private OcsParser.Document fetch(String timelineId) {
        String id = timelineId == null ? "" : timelineId.trim();
        if (!TIMELINE_ID.matcher(id).matches()) throw error(HttpStatus.BAD_REQUEST, "รหัสเอกสารไม่ถูกต้อง");
        return call(() -> OcsParser.document(ocs.document(id)));
    }

    private static <T> T call(java.util.function.Supplier<T> s) {
        try {
            return s.get();
        } catch (OcsParser.NotFoundException e) {
            throw error(HttpStatus.NOT_FOUND, "ไม่พบเอกสารนี้ในเว็บไซต์สำนักงานคณะกรรมการกฤษฎีกา");
        } catch (OcsGateway.OcsUnavailableException | OcsParser.BadAnswerException e) {
            throw error(HttpStatus.BAD_GATEWAY, "ดึงข้อมูลจากเว็บไซต์สำนักงานคณะกรรมการกฤษฎีกาไม่ได้ในขณะนี้ กรุณาลองใหม่ภายหลัง");
        }
    }

    /** The effective date of the text; when missing or before the announcement, the announcement date. */
    private static String effectiveOn(OcsParser.Document d) {
        return blank(d.effectiveOn()) || d.effectiveOn().compareTo(d.publishedOn()) < 0 ? d.publishedOn() : d.effectiveOn();
    }
    /** Law already in the repository: same OCS link, or same name. */
    private static String existing(List<Law> all, String name, String timelineId) {
        return all.stream().filter(l -> (l.sourceUrl != null && l.sourceUrl.endsWith("/doc/" + timelineId)) || (name != null && name.equals(l.name)))
                .map(l -> l.id).findFirst().orElse(null);
    }
    /** Type of LawRules.TYPES the name starts with (พระราชกำหนด and others: none, the Admin picks). */
    public static String suggestedType(String name) {
        if (name == null) return null;
        for (String t : List.of("พระราชบัญญัติ", "กฎกระทรวง", "ประกาศ")) if (name.startsWith(t)) return t;
        return null;
    }
    static String suggestedStatus(String state) {
        return "01".equals(state) ? "ใช้บังคับ" : "02".equals(state) ? "ยังไม่มีผลใช้บังคับ" : null;
    }
}
