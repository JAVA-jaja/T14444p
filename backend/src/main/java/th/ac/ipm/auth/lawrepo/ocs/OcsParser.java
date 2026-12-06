package th.ac.ipm.auth.lawrepo.ocs;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the JSON of {@link OcsGateway} into plain records. The law text arrives as HTML per section (มาตรา, หมวด, …)
 *  and is turned into plain text, one paragraph per line, sections separated by a blank line, footnotes at the end. */
public final class OcsParser {
    /** One search result. publishedOn is yyyy-MM-dd (Christian era); state 01 = in force, 02 = not yet in force. */
    /** One law found by name; regulations = the laws issued under it that OCS lists with it (กฎกระทรวง …). */
    public record Hit(String timelineId, String lawCode, String name, String publishedOn, String state, String snippet, List<Sub> regulations) { }
    /** A law issued under a found law. kind = the OCS group name, e.g. กฎกระทรวง. Opened with the same document call. */
    public record Sub(String timelineId, String kind, String name, String publishedOn, String state) { }
    public record Page(int total, int page, int pages, List<Hit> items) { }
    /** One law version. versionCode = timelineLawCode (law code + version suffix, e.g. ค0082-1B-0001-01). */
    /** timelines = every version OCS keeps of this law (its amendment history), oldest first; gazette = the footnotes
     *  that cite the Royal Gazette (ราชกิจจานุเบกษา เล่ม/ตอน/หน้า/วันที่), in the order OCS lists them. */
    public record Document(String timelineId, String lawCode, String versionCode, String name, String nameEn, String state,
                           String publishedOn, String effectiveOn, int sectionCount, String content,
                           List<Timeline> timelines, List<String> gazette) { }
    /** One version in a law's history. date = the date that version starts (timelineDateAd), state as in Hit. */
    public record Timeline(String timelineId, String versionCode, String date, String state, int seq) { }

    public static class BadAnswerException extends RuntimeException {
        public BadAnswerException(String message) { super(message); }
    }
    /** OCS answered, but has no document with this id. */
    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String message) { super(message); }
    }

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Pattern THAI_DATE = Pattern.compile("^(\\d{1,2})/(\\d{1,2})/(\\d{4})$");
    private static final Pattern ISO_DATE = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
    private static final Pattern NUMERIC_ENTITY = Pattern.compile("&#(x?)([0-9a-fA-F]+);");

    private OcsParser() { }

    private static JsonNode read(String body) {
        try {
            JsonNode n = JSON.readTree(body);
            if (n == null || !n.isObject()) throw new BadAnswerException("not a JSON object");
            return n;
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new BadAnswerException("not JSON");
        }
    }
    private static String text(JsonNode n, String field) {
        JsonNode v = n.get(field);
        return v == null || v.isNull() ? "" : v.asText("").trim();
    }

    public static Page page(String body) {
        JsonNode root = read(body);
        JsonNode meta = root.path("meta");
        List<Hit> items = new ArrayList<>();
        for (JsonNode r : root.path("data")) {
            String id = text(r, "encTimelineID");
            if (id.isEmpty()) continue;
            List<Sub> subs = new ArrayList<>();
            for (JsonNode g : r.path("childrens")) {
                String kind = plain(text(g, "name"));
                for (JsonNode c : g.path("items")) {
                    String cid = text(c, "encTimelineID");
                    if (!cid.isEmpty()) subs.add(new Sub(cid, kind, plain(text(c, "title")), thaiDate(text(c, "date")), text(c, "state")));
                }
            }
            subs.sort(Comparator.comparing(Sub::publishedOn, Comparator.nullsFirst(Comparator.naturalOrder())));
            items.add(new Hit(id, text(r, "lawCode"), plain(text(r, "lawNameTh")), thaiDate(text(r, "publishDate")), text(r, "state"),
                    cut(plain(text(r, "contentlaw")), 200), subs));
        }
        return new Page(meta.path("total").asInt(items.size()), meta.path("page").asInt(1), Math.max(1, meta.path("pages").asInt(1)), items);
    }

    public static Document document(String body) {
        JsonNode root = read(body);
        String code = text(root.path("respHeader"), "errorCode");
        JsonNode b = root.path("respBody");
        JsonNode info = b.path("lawInfo");
        if (!"SUCCESS".equals(code) || info.isMissingNode() || text(info, "lawNameTh").isEmpty()) {
            throw new NotFoundException("no document (" + (code.isEmpty() ? "empty answer" : code) + ")");
        }
        List<JsonNode> sections = new ArrayList<>();
        b.path("lawSections").forEach(sections::add);
        sections.sort(Comparator.comparingInt(s -> s.path("sectionSeq").asInt(0)));
        StringBuilder out = new StringBuilder();
        for (JsonNode s : sections) {
            String t = plain(text(s, "sectionContent"));
            if (t.isEmpty()) continue;
            if (out.length() > 0) out.append("\n\n");
            out.append(t);
        }
        List<String> notes = new ArrayList<>();
        List<String> gazette = new ArrayList<>();
        for (JsonNode f : b.path("footnoteList")) {
            String t = plain(text(f, "footnoteContent"));
            if (!t.isEmpty()) notes.add("[" + text(f, "footnoteDetect") + "] " + t);
            if (t.startsWith("ราชกิจจานุเบกษา") && !gazette.contains(t)) gazette.add(t);
        }
        List<Timeline> timelines = new ArrayList<>();
        for (JsonNode t : b.path("timelines")) {
            String id = text(t, "timelineId");
            if (!id.isEmpty()) timelines.add(new Timeline(id, text(t, "timelineLawCode"), isoDate(text(t, "timelineDateAd")), text(t, "stateId"),
                    t.path("timelineSeq").asInt(0)));
        }
        timelines.sort(Comparator.comparingInt(Timeline::seq));
        if (!notes.isEmpty()) out.append("\n\nเชิงอรรถ\n").append(String.join("\n", notes));
        String published = isoDate(text(info, "publishDateAd"));
        String effective = isoDate(text(info, "effectiveDateStartAd"));
        return new Document(text(info, "timelineId"), text(info, "lawCode"), text(info, "timelineLawCode"), text(info, "lawNameTh"),
                text(info, "lawNameEn"), text(info, "stateId"), published, effective, sections.size(), out.toString(), List.copyOf(timelines),
                List.copyOf(gazette));
    }

    /** HTML → plain text: paragraphs and line breaks become new lines, tags removed, entities decoded, spaces tidied. */
    static String plain(String html) {
        if (html == null || html.isEmpty()) return "";
        String s = html.replaceAll("(?i)<br\\s*/?>", "\n").replaceAll("(?i)</(p|div|li|tr|h[1-6])>", "\n").replaceAll("<[^>]*>", "");
        s = decode(s).replace(' ', ' ');
        List<String> lines = new ArrayList<>();
        for (String line : s.split("\n")) {
            String t = line.replaceAll("[ \\t\\x0B\\f\\r]+", " ").trim();
            if (!t.isEmpty()) lines.add(t);
        }
        return String.join("\n", lines);
    }

    private static String decode(String s) {
        Matcher m = NUMERIC_ENTITY.matcher(s);
        StringBuilder b = new StringBuilder();
        while (m.find()) {
            int cp;
            try { cp = Integer.parseInt(m.group(2), m.group(1).isEmpty() ? 10 : 16); } catch (NumberFormatException e) { cp = '?'; }
            m.appendReplacement(b, Matcher.quoteReplacement(Character.isValidCodePoint(cp) ? new String(Character.toChars(cp)) : ""));
        }
        m.appendTail(b);
        return b.toString().replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&#39;", "'").replace("&apos;", "'").replace("&amp;", "&");
    }

    /** 25/11/2542 (Buddhist era) → 1999-11-25; anything else → "". */
    static String thaiDate(String d) {
        Matcher m = THAI_DATE.matcher(d == null ? "" : d.trim());
        if (!m.matches()) return "";
        int year = Integer.parseInt(m.group(3)) - 543;
        return String.format("%04d-%02d-%02d", year, Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1)));
    }
    private static String isoDate(String d) { return d != null && ISO_DATE.matcher(d).matches() ? d : ""; }
    private static String cut(String s, int n) { return s.length() <= n ? s : s.substring(0, n) + "…"; }
}
