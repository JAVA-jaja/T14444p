package th.ac.ipm.auth.plantcheck.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The sections ("มาตรา") a legal reference names in its title, and their wording in the law text kept by
 *  ระบบคลังกฎหมายและมาตรฐาน (imported from the Office of the Council of State, Thai digits, one section per block
 *  separated by a blank line). Only text that is really in the stored law is returned; nothing is guessed. */
public final class LawSections {
    /** Thai "sub-section" words used after a section number: 15 ทวิ, 15 ฉ, … */
    private static final String SUFFIX = "ทวิ|ตรี|จัตวา|เบญจ|ฉ|สัตต|อัฏฐ|นว|ทศ";
    private static final Pattern CITED = Pattern.compile("มาตรา\\s*([0-9๐-๙]+)(?:\\s+(" + SUFFIX + ")(?![ก-๙]))?");
    private static final int MAX_CHARS = 4000;

    private LawSections() { }

    /** "… มาตรา 15 มาตรา 15 ทวิ และมาตรา 15 ฉ" → ["15", "15 ทวิ", "15 ฉ"] (Arabic digits, no duplicates, in order). */
    public static List<String> cited(String text) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        Matcher m = CITED.matcher(text);
        while (m.find()) {
            String key = arabic(m.group(1)) + (m.group(2) == null ? "" : " " + m.group(2));
            if (!out.contains(key)) out.add(key);
        }
        return out;
    }

    /** The wording of one section ("14", "15 ทวิ") as stored: from the line that starts with "มาตรา ๑๔" up to the next
     *  blank line. Empty when the stored text has no such section. Very long sections are cut (the full text stays in the
     *  law repository). */
    public static Optional<String> text(String content, String key) {
        if (content == null || key == null || key.isBlank()) return Optional.empty();
        String[] parts = key.trim().split("\\s+", 2);
        String head = "มาตรา " + thai(parts[0]) + (parts.length > 1 ? " " + parts[1] : "");
        // the section heading must start a line and be followed by a space (so "มาตรา ๑" does not match "มาตรา ๑๔",
        // and "มาตรา ๑๕" does not match "มาตรา ๑๕ ทวิ")
        Matcher m = Pattern.compile("(?m)^" + Pattern.quote(head) + "(?=[ \\u00A0\\[])").matcher(content);
        while (m.find()) {
            String rest = content.substring(m.start());
            if (parts.length == 1 && rest.substring(head.length()).trim().matches("(?s)^(" + SUFFIX + ")(?![ก-๙]).*")) continue;
            int end = rest.indexOf("\n\n");
            String section = (end < 0 ? rest : rest.substring(0, end)).trim();
            if (section.length() > MAX_CHARS) section = section.substring(0, MAX_CHARS).trim() + " …";
            return Optional.of(section);
        }
        return Optional.empty();
    }

    /** A term defined in the law's definitions section: “ส่วนขยายพันธุ์” หมายความว่า … (section = "3"). */
    public record Definition(String term, String meaning, String section) { }

    /** “X” หมายความว่า … or “X” หรือ “Y” หมายความว่า … at the start of a line (as in the definitions section). */
    private static final Pattern DEFINES = Pattern.compile("(?m)^[ \u00A0]*((?:[“\"][^”\"\n]{1,60}[”\"]\\s*(?:หรือ|และ)?\\s*)+)หมายความว่า[ \u00A0]*(.+)$");
    private static final Pattern QUOTED = Pattern.compile("[“\"]([^”\"\n]{1,60})[”\"]");
    private static final Pattern SECTION_HEAD = Pattern.compile("(?m)^มาตรา ([๐-๙0-9]+(?: (?:" + SUFFIX + "))?)(?=[ \u00A0\\[])");
    private static final int MAX_MEANING = 1000;

    /** Every term the stored law text defines, with its meaning (the rest of that line) and the section it is in.
     *  Only definitions really written in the text are returned; a term the law does not define gets nothing. */
    public static List<Definition> definitions(String content) {
        List<Definition> out = new ArrayList<>();
        if (content == null) return out;
        Matcher m = DEFINES.matcher(content);
        while (m.find()) {
            String meaning = m.group(2).trim();
            if (meaning.length() > MAX_MEANING) meaning = meaning.substring(0, MAX_MEANING).trim() + " …";
            String section = null;
            Matcher h = SECTION_HEAD.matcher(content.substring(0, m.start()));
            while (h.find()) section = arabic(h.group(1));
            Matcher q = QUOTED.matcher(m.group(1));
            while (q.find()) {
                String term = q.group(1).trim();
                if (!term.isEmpty() && out.stream().noneMatch(d -> d.term().equals(term))) out.add(new Definition(term, meaning, section));
            }
        }
        return out;
    }

    static String arabic(String digits) {
        StringBuilder b = new StringBuilder();
        for (char c : digits.toCharArray()) b.append(c >= '๐' && c <= '๙' ? (char) ('0' + (c - '๐')) : c);
        return b.toString();
    }

    static String thai(String digits) {
        StringBuilder b = new StringBuilder();
        for (char c : digits.toCharArray()) b.append(c >= '0' && c <= '9' ? (char) ('๐' + (c - '0')) : c);
        return b.toString();
    }
}
