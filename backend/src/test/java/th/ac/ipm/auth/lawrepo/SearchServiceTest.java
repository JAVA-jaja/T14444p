package th.ac.ipm.auth.lawrepo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import th.ac.ipm.auth.lawrepo.model.Law;
import th.ac.ipm.auth.lawrepo.model.LawSummary;
import th.ac.ipm.auth.lawrepo.model.LawVersion;
import th.ac.ipm.auth.lawrepo.model.PlantLink;
import th.ac.ipm.auth.lawrepo.model.SearchLog;
import th.ac.ipm.auth.lawrepo.model.Topic;
import th.ac.ipm.auth.lawrepo.store.LawTable;
import th.ac.ipm.auth.lawrepo.store.SearchLogTable;
import th.ac.ipm.auth.lawrepo.store.SummaryTable;
import th.ac.ipm.auth.lawrepo.store.TopicTable;
import th.ac.ipm.auth.lawrepo.service.SearchService;
import th.ac.ipm.auth.lawrepo.service.SearchService.Criteria;
import th.ac.ipm.auth.lawrepo.service.SearchService.Scope;
import th.ac.ipm.auth.platform.PlantDirectory;

/** Search (3.3–3.4): keyword scopes, filters, and the user's search log. */
class SearchServiceTest {
    LawTable laws = mock(LawTable.class);
    TopicTable topics = mock(TopicTable.class);
    SummaryTable summaries = mock(SummaryTable.class);
    SearchLogTable logs = mock(SearchLogTable.class);
    SearchService service = new SearchService(laws, topics, summaries, logs, PlantDirectory.demo());

    static Law law(String id, String name, String type, String status, String content, String topicId, String plantId) {
        Law l = new Law(); l.id = id; l.name = name; l.type = type; l.status = status;
        LawVersion v = new LawVersion(); v.no = 1; v.content = content; l.versions = new ArrayList<>(List.of(v));
        l.topicIds = new ArrayList<>(List.of(topicId));
        l.plants = new ArrayList<>(List.of(new PlantLink(plantId, "อ้างอิงทั่วไป")));
        return l;
    }

    @BeforeEach void setUp() {
        when(laws.findAll()).thenAnswer(i -> new ArrayList<>(List.of(
                law("L10", "มาตรฐาน GAP ข้าว", "มาตรฐาน GAP", "ใช้บังคับ", "น้ำสะอาด", "T5", "PLT-000123"),
                law("L2", "พ.ร.บ. คุ้มครองพันธุ์พืช", "พระราชบัญญัติ", "ยกเลิกแล้ว", "ผู้ปรับปรุงพันธุ์", "T1", "PLT-000502"))));
        when(topics.findAll()).thenReturn(List.of(new Topic("T1", "การขึ้นทะเบียนพันธุ์"), new Topic("T5", "การผลิตที่ดี")));
        LawSummary s = new LawSummary(); s.lawId = "L2"; s.versionNo = 1; s.sections = List.of(new LawSummary.Section("ใคร", "เกษตรกรเก็บเมล็ดได้"));
        when(summaries.findAll()).thenReturn(List.of(s));
    }

    List<String> search(String kw, Scope scope) { return service.search(new Criteria(kw, scope, null, null, null, null, null, List.of()), "u"); }

    @Test void keywordScopes() {
        var e = assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> search(" ", null), "no condition → 400");
        assertEquals(org.springframework.http.HttpStatus.BAD_REQUEST, e.getStatusCode());
        verify(logs, never()).save(any());
        assertEquals(List.of("L2"), service.search(new Criteria(null, null, null, null, null, null, "ยกเลิกแล้ว", List.of()), "u"), "one filter is enough");
        assertEquals(List.of("L10"), search("gap", null), "case-insensitive");
        assertEquals(List.of("L2"), search("เก็บเมล็ด", null));
        assertEquals(List.of(), search("เก็บเมล็ด", new Scope(true, true, false)));
        assertEquals(List.of(), search("น้ำสะอาด", new Scope(true, false, true)));
        assertEquals(List.of("L2"), search("ขึ้นทะเบียน", new Scope(true, false, false)), "topic names count as name scope");
        assertEquals(List.of("L2"), search("ทุเรียน", null), "plant names count too");
    }

    @Test void filtersCombineAndEverySearchIsLogged() {
        var ids = service.search(new Criteria(null, null, null, "ข้าว", null, "มาตรฐาน GAP", "ใช้บังคับ", List.of("ชื่อพืช: ข้าว")), "ผู้ใช้ ก");
        assertEquals(List.of("L10"), ids);
        assertEquals(List.of(), service.search(new Criteria(null, null, null, null, "T1", null, "ใช้บังคับ", null), "ผู้ใช้ ก"));
        verify(logs, times(2)).save(argThat((SearchLog l) -> "ผู้ใช้ ก".equals(l.userName) && l.conditions != null));
        verify(logs).save(argThat((SearchLog l) -> "plant + type + status".equals(l.searchType) && l.keyword == null));
        verify(logs).save(argThat((SearchLog l) -> "topic + status".equals(l.searchType)));
    }
}
