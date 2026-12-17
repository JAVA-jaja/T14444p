package th.ac.ipm.auth.platform.master;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Table "Country": real reference data, not demo data. All ISO 3166-1 countries except Thailand (the table holds
 *  destination countries; RuleScope.CountryId and CheckRecord.destinationCountry_Id are its only users in the combined
 *  database diagram, both in ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม). Names: resources/platform/countries-th.tsv
 *  (generated from the JDK's CLDR data; the web page has the same list in src/shared/data/countries.js).
 *  CountryId: the 6 countries of the first demo data keep their ids, every other id is a UUID derived from the code,
 *  so every database gets the same ids. */
public final class CountryReference {
    public record Entry(String code, String name, String nameEn) { }

    static final String FILE = "/platform/countries-th.tsv";
    /** Ids already stored in RuleScope / CheckRecord rows of existing databases. */
    private static final Map<String, String> FIXED_IDS = Map.of(
            "CN", "7d3f1c2e-0000-4000-8000-000000000201", "JP", "7d3f1c2e-0000-4000-8000-000000000202",
            "VN", "7d3f1c2e-0000-4000-8000-000000000203", "LA", "7d3f1c2e-0000-4000-8000-000000000204",
            "MY", "7d3f1c2e-0000-4000-8000-000000000205", "US", "7d3f1c2e-0000-4000-8000-000000000206");
    private static volatile List<Entry> entries;

    private CountryReference() { }

    /** Every country in Thai alphabetical order. */
    public static List<Entry> entries() {
        List<Entry> e = entries;
        if (e == null) entries = e = Collections.unmodifiableList(read());
        return e;
    }

    public static String idOf(String code) {
        String fixed = FIXED_IDS.get(code);
        return fixed != null ? fixed : UUID.nameUUIDFromBytes(("Country:" + code).getBytes(StandardCharsets.UTF_8)).toString();
    }

    /** Rows for table Country. */
    public static List<CountryRecord> records() {
        return entries().stream().map(x -> {
            CountryRecord c = new CountryRecord(); c.id = idOf(x.code()); c.countryCode = x.code(); c.countryName = x.name();
            return c;
        }).toList();
    }

    private static List<Entry> read() {
        try (InputStream in = CountryReference.class.getResourceAsStream(FILE)) {
            if (in == null) throw new IllegalStateException("missing " + FILE);
            List<Entry> out = new ArrayList<>();
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] p = line.split("\t");
                if (p.length < 3 || !p[0].matches("[A-Z]{2}")) throw new IllegalStateException("bad line in " + FILE + ": " + line);
                out.add(new Entry(p[0], p[1].trim(), p[2].trim()));
            }
            return out;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
