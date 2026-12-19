package th.ac.ipm.auth.lawrepo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.lawrepo.model.Law;
import th.ac.ipm.auth.lawrepo.model.LawVersion;
import th.ac.ipm.auth.lawrepo.ocs.OcsGateway;
import th.ac.ipm.auth.lawrepo.ocs.OcsParser;
import th.ac.ipm.auth.lawrepo.service.LawImportService;
import th.ac.ipm.auth.lawrepo.service.LawImportService.ImportInput;
import th.ac.ipm.auth.lawrepo.service.LawService;
import th.ac.ipm.auth.lawrepo.store.EditTable;
import th.ac.ipm.auth.lawrepo.store.LawTable;
import th.ac.ipm.auth.lawrepo.store.SummaryTable;
import th.ac.ipm.auth.lawrepo.store.TopicTable;
import th.ac.ipm.auth.lawrepo.store.VerificationTable;
import th.ac.ipm.auth.platform.PlantDirectory;
import th.ac.ipm.auth.platform.Sequences;

/** Import from สำนักงานคณะกรรมการกฤษฎีกา: reading the OCS answers, and saving as a new law or a new version.
 *  The JSON below is a shortened copy of real answers (same fields and HTML markup). */
class LawImportServiceTest {
    static final String ID = "UElvRzhtb0wxUmhQd3hxUVBvVk0xUT09";

    static final String SEARCH = """
        {"meta":{"page":"1","perpage":"10","total":2,"pages":1},
         "data":[
          {"lawCode":"ค0082-1B-0001","lawNameTh":"พระราชบัญญัติคุ้มครอง<mark>พันธุ์</mark><mark>พืช</mark> พ.ศ. 2542","contentlaw":"พระราชบัญญัติแก้ไข&nbsp;เพิ่มเติม",
           "encTimelineID":"UElvRzhtb0wxUmhQd3hxUVBvVk0xUT09","year":"1999","publishDate":"25/11/2542","state":"01","childrens":[]},
          {"lawCode":"พ0005-1B-0001","lawNameTh":"พระราชบัญญัติ<mark>พันธุ์</mark><mark>พืช</mark> พ.ศ. 2518","contentlaw":"",
           "encTimelineID":"MHE4ZFAxT0krTmVhWTh0RXpna00xUT09","year":"1975","publishDate":"19/2/2518","state":"01",
           "childrens":[{"name":"กฎกระทรวง","items":[
             {"title":"กฎกระทรวงกำหนดหลักเกณฑ์ วิธีการและเงื่อนไขการขออนุญาต","date":"2/6/2549","encTimelineID":"VGdzSlR5ZWd0M0Z4ZFd0TUlQRVAydz09","state":"01"},
             {"title":"กฎกระทรวง ฉบับที่ 4 (พ.ศ. 2521) ออกตามความในพระราชบัญญัติ<mark>พันธุ์</mark><mark>พืช</mark> พ.ศ. 2518","date":"20/6/2521","encTimelineID":"QzFPSVgySjlLVjJNNVJPSklmaFU3Zz09","state":"01"},
             {"title":"ไม่มีรหัส","date":"1/1/2530","encTimelineID":"","state":"01"}]}]}]}
        """;

    static final String DOC = """
        {"respHeader":{"errorCode":"SUCCESS","errorDesc":"สำเร็จ"},
         "respBody":{"hasSection":true,
          "lawInfo":{"timelineId":"UElvRzhtb0wxUmhQd3hxUVBvVk0xUT09","timelineLawCode":"ค0082-1B-0001-01","lawCode":"ค0082-1B-0001",
                     "lawNameTh":"พระราชบัญญัติคุ้มครองพันธุ์พืช พ.ศ. 2542","lawNameEn":"PLANT VARIETY PROTECTION ACT, B.E. 2542 (1999)\\n",
                     "stateId":"01","publishDateAd":"1999-11-25","effectiveDateStartAd":"2017-02-12"},
          "lawSections":[
           {"sectionId":881742,"sectionTypeId":"4","sectionNo":"1","sectionSeq":87,"sectionLabel":"มาตรา 1",
            "sectionContent":"<p style=\\"text-indent:72.0pt;\\"><span id=\\"S1\\"></span><span>มาตรา ๑</span><span>  พระราชบัญญัตินี้เรียกว่า </span><span>“</span><span>พระราชบัญญัติคุ้มครองพันธุ์พืช พ.ศ. ๒๕๔๒</span><span>”</span></p>"},
           {"sectionId":881739,"sectionTypeId":"1","sectionSeq":84,"sectionLabel":"ชื่อกฎหมาย",
            "sectionContent":"<p style=\\"text-align:center;\\"><span>พระราชบัญญัติ</span></p><p><span>คุ้มครองพันธุ์พืช</span></p>"},
           {"sectionId":881743,"sectionTypeId":"4","sectionNo":"2","sectionSeq":88,"sectionLabel":"มาตรา 2",
            "sectionContent":"<p><span>มาตรา </span><span><span href=\\"#foot-1\\" class=\\"footnote-detect\\">๒</span></span><span>  ให้ใช้บังคับ&amp;ตั้งแต่วันถัดจากวันประกาศ</span></p>"}],
          "footnoteList":[{"footnoteUuid":"1","footnoteDetect":"๒","footnoteContent":"ราชกิจจานุเบกษา เล่ม ๑๑๖/ตอนที่ ๑๑๘ ก/หน้า ๑๕"},
                          {"footnoteUuid":"2","footnoteDetect":"๖๙","footnoteContent":"มาตรา ๖๙ แก้ไขเพิ่มเติมโดยพระราชบัญญัติ พ.ศ. ๒๕๖๐"}],
          "timelines":[{"timelineId":"UElvRzhtb0wxUmhQd3hxUVBvVk0xUT09","timelineLawCode":"ค0082-1B-0001-01","stateId":"01","timelineDateAd":"2017-02-12","timelineSeq":2},
                       {"timelineId":"QXJGdytZMVE5RHMzTlFnYUZFT0cxUT09","timelineLawCode":"ค0082-1B-0001-00","stateId":"00","timelineDateAd":"1999-11-26","timelineSeq":1}]}}
        """;

    LawTable laws = mock(LawTable.class);
    EditTable edits = mock(EditTable.class);
    Sequences sequences = mock(Sequences.class);
    LawService lawService = new LawService(laws, mock(TopicTable.class), mock(SummaryTable.class), mock(VerificationTable.class), edits,
            PlantDirectory.demo(), sequences);
    FakeOcs ocs = new FakeOcs();
    LawImportService service = new LawImportService(ocs, lawService, laws);
    List<Law> stored = new ArrayList<>();

    static class FakeOcs implements OcsGateway {
        String search = SEARCH, doc = DOC; boolean down; String lastWords;
        Map<String, String> others = new java.util.HashMap<>(); // other versions of the law, by timelineId
        @Override public String search(String words, int page, int perPage) { lastWords = words; if (down) throw new OcsUnavailableException("down", null); return search; }
        @Override public String document(String id) { if (down) throw new OcsUnavailableException("down", null); return others.getOrDefault(id, doc); }
    }

    @BeforeEach void setUp() {
        AtomicInteger n = new AtomicInteger(100);
        when(sequences.next(anyString(), any())).thenAnswer(i -> n.incrementAndGet());
        when(laws.findAll()).thenAnswer(i -> new ArrayList<>(stored));
        when(laws.findById(anyString())).thenAnswer(i -> stored.stream().filter(l -> l.id.equals(i.getArgument(0))).findFirst());
    }

    static HttpStatus status(Runnable r) {
        return HttpStatus.valueOf(assertThrows(ResponseStatusException.class, r::run).getStatusCode().value());
    }

    @Test void parsesSearchResults() {
        OcsParser.Page p = OcsParser.page(SEARCH);
        assertEquals(2, p.total());
        OcsParser.Hit h = p.items().get(0);
        assertEquals("พระราชบัญญัติคุ้มครองพันธุ์พืช พ.ศ. 2542", h.name(), "the <mark> highlight is removed");
        assertEquals("1999-11-25", h.publishedOn(), "Buddhist-era date → Christian-era ISO date");
        assertEquals("1975-02-19", p.items().get(1).publishedOn());
        assertEquals("พระราชบัญญัติแก้ไข เพิ่มเติม", h.snippet());
        assertTrue(h.regulations().isEmpty());
        var regs = p.items().get(1).regulations();
        assertEquals(2, regs.size(), "rows without a document id are left out");
        assertEquals("กฎกระทรวง ฉบับที่ 4 (พ.ศ. 2521) ออกตามความในพระราชบัญญัติพันธุ์พืช พ.ศ. 2518", regs.get(0).name(), "oldest first, no <mark>");
        assertEquals("1978-06-20", regs.get(0).publishedOn());
        assertEquals("กฎกระทรวง", regs.get(0).kind());
        assertEquals("VGdzSlR5ZWd0M0Z4ZFd0TUlQRVAydz09", regs.get(1).timelineId());
    }

    @Test void suggestsTypeFromName() {
        assertEquals("พระราชบัญญัติ", LawImportService.suggestedType("พระราชบัญญัติพันธุ์พืช พ.ศ. 2518"));
        assertEquals("กฎกระทรวง", LawImportService.suggestedType("กฎกระทรวง ฉบับที่ 4 (พ.ศ. 2521)"));
        assertEquals("ประกาศ", LawImportService.suggestedType("ประกาศกระทรวงเกษตรและสหกรณ์"));
        assertNull(LawImportService.suggestedType("พระราชกำหนด…"));
    }

    @Test void turnsSectionsIntoPlainTextInOrder() {
        OcsParser.Document d = OcsParser.document(DOC);
        assertEquals("ค0082-1B-0001-01", d.versionCode());
        assertEquals(3, d.sectionCount());
        assertEquals("""
            พระราชบัญญัติ
            คุ้มครองพันธุ์พืช

            มาตรา ๑ พระราชบัญญัตินี้เรียกว่า “พระราชบัญญัติคุ้มครองพันธุ์พืช พ.ศ. ๒๕๔๒”

            มาตรา ๒ ให้ใช้บังคับ&ตั้งแต่วันถัดจากวันประกาศ

            เชิงอรรถ
            [๒] ราชกิจจานุเบกษา เล่ม ๑๑๖/ตอนที่ ๑๑๘ ก/หน้า ๑๕
            [๖๙] มาตรา ๖๙ แก้ไขเพิ่มเติมโดยพระราชบัญญัติ พ.ศ. ๒๕๖๐""", d.content());
    }

    @Test void unknownDocumentIs404AndSiteDownIs502() {
        ocs.doc = "{\"respHeader\":{\"errorCode\":\"E0001\"},\"respBody\":{}}";
        assertEquals(HttpStatus.NOT_FOUND, status(() -> service.preview(ID)));
        ocs.doc = "<html>maintenance</html>";
        assertEquals(HttpStatus.BAD_GATEWAY, status(() -> service.preview(ID)));
        ocs.down = true;
        assertEquals(HttpStatus.BAD_GATEWAY, status(() -> service.search("พันธุ์พืช", 1)));
    }

    @Test void checksSearchWordsAndDocumentId() {
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.search(" ก ", 1)));
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.search("ก".repeat(101), 1)));
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.preview("../../etc")));
        service.search("  พันธุ์   พืช ", null);
        assertEquals("พันธุ์ พืช", ocs.lastWords);
    }

    @Test void previewSuggestsTypeStatusAndMarksLawsAlreadyInTheRepository() {
        LawImportService.Preview p = service.preview(ID);
        assertEquals("พระราชบัญญัติ", p.suggestedType());
        assertEquals("ใช้บังคับ", p.suggestedStatus());
        assertEquals("2017-02-12", p.effectiveOn());
        assertEquals(LawImportService.DOC_URL + ID, p.sourceUrl());
        assertNull(p.existingLawId());

        Law same = new Law(); same.id = "L9"; same.name = "พระราชบัญญัติคุ้มครองพันธุ์พืช พ.ศ. 2542"; stored.add(same);
        assertEquals("L9", service.preview(ID).existingLawId());
        assertEquals("L9", service.search("พันธุ์พืช", 1).items().get(0).existingLawId());
        assertNull(service.search("พันธุ์พืช", 1).items().get(1).existingLawId());
    }

    @Test void importsANewLawWithItsFullTextAndOneEditRecord() {
        Map<String, Object> r = service.importLaw(new ImportInput(ID, "พระราชบัญญัติ", "ใช้บังคับ", " คุ้มครองนักปรับปรุงพันธุ์ ", null, null), "admin");
        assertEquals(1, r.get("no"));
        ArgumentCaptor<Law> saved = ArgumentCaptor.forClass(Law.class);
        verify(laws).save(saved.capture());
        Law l = saved.getValue();
        assertEquals(r.get("id"), l.id);
        assertEquals("พระราชบัญญัติคุ้มครองพันธุ์พืช พ.ศ. 2542", l.name);
        assertEquals(LawImportService.SOURCE, l.source);
        assertEquals(LawImportService.DOC_URL + ID, l.sourceUrl);
        assertEquals("คุ้มครองนักปรับปรุงพันธุ์", l.description);
        LawVersion v = l.versions.get(0);
        assertEquals("1999-11-25", v.publishedOn);
        assertEquals("2017-02-12", v.effectiveOn);
        assertTrue(v.content.startsWith("พระราชบัญญัติ\nคุ้มครองพันธุ์พืช"));
        assertTrue(v.changeNote.contains("ค0082-1B-0001-01"));
        verify(edits, times(1)).save(argThat(e -> "เพิ่มกฎหมาย".equals(e.type) && e.detail.contains("สำนักงานคณะกรรมการกฤษฎีกา")), any(), any());
    }

    @Test void newLawNeedsTypeAndStatusAndAUniqueName() {
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.importLaw(new ImportInput(ID, "", "ใช้บังคับ", null, null, null), "admin")));
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.importLaw(new ImportInput(ID, "พระราชบัญญัติ", "?", null, null, null), "admin")));
        Law same = new Law(); same.id = "L9"; same.name = "พระราชบัญญัติคุ้มครองพันธุ์พืช พ.ศ. 2542"; stored.add(same);
        assertEquals(HttpStatus.CONFLICT, status(() -> service.importLaw(new ImportInput(ID, "พระราชบัญญัติ", "ใช้บังคับ", null, null, null), "admin")));
        verify(laws, never()).save(any());
    }

    @Test void importsAsANewVersionOfAnExistingLaw() {
        Law l = new Law(); l.id = "L3"; l.name = "พระราชบัญญัติคุ้มครองพันธุ์พืช (ตัวอย่าง)"; l.type = "พระราชบัญญัติ"; l.status = "ใช้บังคับ"; l.source = "เดิม";
        LawVersion v1 = new LawVersion(); v1.no = 1; v1.publishedOn = "2000-01-01"; v1.effectiveOn = "2000-01-01"; v1.content = "เดิม";
        l.versions = new ArrayList<>(List.of(v1));
        stored.add(l);
        Map<String, Object> r = service.importLaw(new ImportInput(ID, null, null, null, "L3", null), "admin");
        assertEquals(Map.of("id", "L3", "no", 2), r);
        assertEquals(2, l.versions.size());
        assertEquals(1, l.versions.get(1).previousNo);
        assertEquals(LawImportService.DOC_URL + ID, l.sourceUrl, "the source link follows the new version");
        assertEquals("เดิม", l.source);
        assertEquals(HttpStatus.NOT_FOUND, status(() -> service.importLaw(new ImportInput(ID, null, null, null, "L404", null), "admin")));
    }

    static final String OLD_ID = "QXJGdytZMVE5RHMzTlFnYUZFT0cxUT09";
    /** The first version of the same law: other code, dates and text. */
    static String oldDoc() {
        return DOC.replace("\"timelineId\":\"UElvRzhtb0wxUmhQd3hxUVBvVk0xUT09\",\"timelineLawCode\":\"ค0082-1B-0001-01\",\"lawCode\"",
                        "\"timelineId\":\"" + OLD_ID + "\",\"timelineLawCode\":\"ค0082-1B-0001-00\",\"lawCode\"")
                .replace("\"effectiveDateStartAd\":\"2017-02-12\"", "\"effectiveDateStartAd\":\"1999-11-26\"")
                .replace("ให้ใช้บังคับ&amp;ตั้งแต่วันถัดจากวันประกาศ", "ฉบับเดิม");
    }

    @Test void keepsTheAmendmentHistoryAndTheRoyalGazetteCitations() {
        OcsParser.Document d = OcsParser.document(DOC);
        assertEquals(List.of("ค0082-1B-0001-00", "ค0082-1B-0001-01"), d.timelines().stream().map(OcsParser.Timeline::versionCode).toList(), "oldest first");
        assertEquals(List.of("ราชกิจจานุเบกษา เล่ม ๑๑๖/ตอนที่ ๑๑๘ ก/หน้า ๑๕"), d.gazette(), "only footnotes that cite the Gazette");
        LawImportService.Preview p = service.preview(ID);
        assertEquals(2, p.history().size());
        assertTrue(p.history().get(1).current());
        assertEquals(LawImportService.DOC_URL + OLD_ID, p.history().get(0).sourceUrl());
        service.importLaw(new ImportInput(ID, "พระราชบัญญัติ", "ใช้บังคับ", null, null, null), "admin");
        ArgumentCaptor<Law> saved = ArgumentCaptor.forClass(Law.class);
        verify(laws).save(saved.capture());
        String note = saved.getValue().versions.get(0).changeNote;
        assertTrue(note.contains("ฉบับที่ 2 จาก 2") && note.contains("เริ่มใช้ 2017-02-12") && note.contains("ราชกิจจานุเบกษา เล่ม ๑๑๖"), note);
    }

    @Test void importsTheEarlierVersionsFirstWhenAsked() {
        ocs.others.put(OLD_ID, oldDoc());
        doAnswer(i -> { Law l = i.getArgument(0); stored.removeIf(x -> x.id.equals(l.id)); stored.add(l); return null; }).when(laws).save(any());
        Map<String, Object> r = service.importLaw(new ImportInput(ID, "พระราชบัญญัติ", "ใช้บังคับ", null, null, null, true), "admin");
        assertEquals(2, r.get("no"));
        Law l = stored.get(0);
        assertEquals(List.of("1999-11-26", "2017-02-12"), l.versions.stream().map(v -> v.effectiveOn).toList());
        assertTrue(l.versions.get(0).content.contains("ฉบับเดิม"));
        assertTrue(l.versions.get(0).changeNote.contains("ค0082-1B-0001-00"));
        assertEquals(1, l.versions.get(1).previousNo);
        assertEquals(LawImportService.DOC_URL + ID, l.sourceUrl, "the link is the latest version's");
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.importLaw(new ImportInput(ID, null, null, null, l.id, null, true), "admin")));
    }

    @Test void documentWithoutTextIsNotImported() {
        ocs.doc = DOC.replaceAll("\"lawSections\":\\[[\\s\\S]*?\\]\\s*,\\s*\"footnoteList\":\\[[^\\]]*\\]", "\"lawSections\":[],\"footnoteList\":[]");
        assertEquals(0, service.preview(ID).sectionCount());
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, status(() -> service.importLaw(new ImportInput(ID, "พระราชบัญญัติ", "ใช้บังคับ", null, null, null), "admin")));
    }
}
