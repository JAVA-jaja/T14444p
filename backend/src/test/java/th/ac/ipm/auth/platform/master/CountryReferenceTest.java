package th.ac.ipm.auth.platform.master;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Table Country's reference list: every ISO 3166-1 country except Thailand, ids that stay the same. */
class CountryReferenceTest {
    @Test void fullListWithoutThailand() {
        List<CountryReference.Entry> all = CountryReference.entries();
        assertEquals(248, all.size());
        assertTrue(all.stream().noneMatch(e -> e.code().equals("TH")));
        Set<String> codes = new HashSet<>();
        all.forEach(e -> {
            assertTrue(codes.add(e.code()), "code once: " + e.code());
            assertFalse(e.name().isBlank(), "Thai name: " + e.code());
            assertFalse(e.nameEn().isBlank(), "English name: " + e.code());
        });
        assertEquals("ญี่ปุ่น", all.stream().filter(e -> e.code().equals("JP")).findFirst().orElseThrow().name());
    }

    @Test void idsStayTheSame() {
        assertEquals("7d3f1c2e-0000-4000-8000-000000000201", CountryReference.idOf("CN"));
        assertEquals("7d3f1c2e-0000-4000-8000-000000000206", CountryReference.idOf("US"));
        assertEquals(CountryReference.idOf("FR"), CountryReference.idOf("FR"));
        Set<String> ids = new HashSet<>();
        CountryReference.records().forEach(r -> assertTrue(ids.add(r.id), "id once: " + r.countryCode));
    }
}
