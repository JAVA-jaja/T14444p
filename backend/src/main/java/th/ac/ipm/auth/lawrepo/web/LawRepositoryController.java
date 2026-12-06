package th.ac.ipm.auth.lawrepo.web;

import static th.ac.ipm.auth.platform.CurrentUser.ADMIN;
import static th.ac.ipm.auth.platform.CurrentUser.FARMER;
import static th.ac.ipm.auth.platform.CurrentUser.VERIFIER;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import th.ac.ipm.auth.lawrepo.model.EditRecord;
import th.ac.ipm.auth.lawrepo.model.Law;
import th.ac.ipm.auth.lawrepo.model.LawSummary;
import th.ac.ipm.auth.lawrepo.model.SearchLog;
import th.ac.ipm.auth.lawrepo.model.Topic;
import th.ac.ipm.auth.lawrepo.model.Verification;
import th.ac.ipm.auth.lawrepo.service.LawImportService;
import th.ac.ipm.auth.lawrepo.service.LawService;
import th.ac.ipm.auth.lawrepo.service.SearchService;
import th.ac.ipm.auth.platform.CurrentUser;

/** API of ระบบคลังกฎหมายและมาตรฐาน. Permissions follow frontend law-repository/permissions.js:
 *  everyone signed in: laws, topics, search, verification dates/history · Admin/Verifier/Farmer: summaries ·
 *  Admin: edit history and all changes · Admin/Verifier: record verification results.
 *  Lists a role may not see come back empty (the frontend loads every list once for all roles). */
@RestController
@RequestMapping("/api/law-repository")
public class LawRepositoryController {
    public record NameBody(String name) { }
    public record TopicLinkBody(String topicId) { }
    public record PlantLinkBody(String plantId, String relation) { }

    private final LawService laws;
    private final SearchService search;
    private final LawImportService imports;

    public LawRepositoryController(LawService laws, SearchService search, LawImportService imports) {
        this.laws = laws; this.search = search; this.imports = imports;
    }

    private static CurrentUser user(HttpServletRequest rq) { return CurrentUser.from(rq); }
    private static String admin(HttpServletRequest rq) { return CurrentUser.from(rq).require(ADMIN).name(); }

    /* ---- read ---- */
    @GetMapping("/laws") public List<Law> listLaws(HttpServletRequest rq) { user(rq); return laws.listLaws(); }
    @GetMapping("/topics") public List<Topic> listTopics(HttpServletRequest rq) { user(rq); return laws.listTopics(); }
    @GetMapping("/verifications") public List<Verification> listVerifications(HttpServletRequest rq) { user(rq); return laws.listVerifications(); }
    @GetMapping("/summaries") public List<LawSummary> listSummaries(HttpServletRequest rq) {
        return user(rq).has(ADMIN, VERIFIER, FARMER) ? laws.listSummaries() : List.of();
    }
    @GetMapping("/edits") public List<EditRecord> listEdits(HttpServletRequest rq) { return user(rq).has(ADMIN) ? laws.listEdits() : List.of(); }

    /* ---- search (3.4) ---- */
    @PostMapping("/laws/search")
    public List<String> search(@RequestBody SearchService.Criteria criteria, HttpServletRequest rq) { return search.search(criteria, user(rq).name()); }
    @GetMapping("/search-logs/me") public List<SearchLog> mySearchLog(HttpServletRequest rq) { return search.mine(user(rq).name()); }

    /* ---- law main data (3.1) ---- */
    @PostMapping("/laws") @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createLaw(@RequestBody LawService.LawInput body, HttpServletRequest rq) { return laws.createLaw(body, admin(rq)); }
    @PutMapping("/laws/{id}")
    public Map<String, Object> updateLaw(@PathVariable String id, @RequestBody LawService.LawInput body, HttpServletRequest rq) { return laws.updateLaw(id, body, admin(rq)); }

    /* ---- versions (3.2) ---- */
    @PutMapping("/laws/{id}/versions/{no}/content")
    public void saveContent(@PathVariable String id, @PathVariable int no, @RequestBody LawService.VersionInput body, HttpServletRequest rq) { laws.saveVersionContent(id, no, body, admin(rq)); }
    @PatchMapping("/laws/{id}/versions/{no}")
    public void editMinor(@PathVariable String id, @PathVariable int no, @RequestBody LawService.VersionInput body, HttpServletRequest rq) { laws.editVersionMinor(id, no, body, admin(rq)); }
    @PostMapping("/laws/{id}/versions") @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createVersion(@PathVariable String id, @RequestBody LawService.VersionInput body, HttpServletRequest rq) { return laws.createVersion(id, body, admin(rq)); }

    /* ---- summary (FR6) ---- */
    @PutMapping("/laws/{id}/versions/{no}/summary")
    public void saveSummary(@PathVariable String id, @PathVariable int no, @RequestBody LawService.SummaryInput body, HttpServletRequest rq) { laws.saveSummary(id, no, body, admin(rq)); }

    /* ---- topics (3.8) ---- */
    @PostMapping("/topics") @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createTopic(@RequestBody NameBody body, HttpServletRequest rq) { admin(rq); return laws.createTopic(body.name()); }
    @PutMapping("/topics/{topicId}")
    public void renameTopic(@PathVariable String topicId, @RequestBody NameBody body, HttpServletRequest rq) { admin(rq); laws.renameTopic(topicId, body.name()); }
    @PostMapping("/laws/{lawId}/topics")
    public void linkTopic(@PathVariable String lawId, @RequestBody TopicLinkBody body, HttpServletRequest rq) { laws.linkTopic(lawId, body.topicId(), admin(rq)); }
    @DeleteMapping("/laws/{lawId}/topics/{topicId}")
    public void unlinkTopic(@PathVariable String lawId, @PathVariable String topicId, HttpServletRequest rq) { laws.unlinkTopic(lawId, topicId, admin(rq)); }

    /* ---- plant links (3.8) ---- */
    @PostMapping("/laws/{lawId}/plants")
    public void linkPlant(@PathVariable String lawId, @RequestBody PlantLinkBody body, HttpServletRequest rq) { laws.linkPlant(lawId, body.plantId(), body.relation(), admin(rq)); }
    @DeleteMapping("/laws/{lawId}/plants/{plantId}")
    public void unlinkPlant(@PathVariable String lawId, @PathVariable String plantId, HttpServletRequest rq) { laws.unlinkPlant(lawId, plantId, admin(rq)); }

    /* ---- import real laws from สำนักงานคณะกรรมการกฤษฎีกา (Admin) ---- */
    @GetMapping("/import/ocs/search")
    public LawImportService.SearchResult searchOcs(@RequestParam("q") String q, @RequestParam(value = "page", required = false) Integer page, HttpServletRequest rq) {
        admin(rq); return imports.search(q, page);
    }
    @GetMapping("/import/ocs/document") // ?id=… (the id is base64 and may contain "/")
    public LawImportService.Preview previewOcs(@RequestParam("id") String timelineId, HttpServletRequest rq) { admin(rq); return imports.preview(timelineId); }
    @PostMapping("/import/ocs") @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> importOcs(@RequestBody LawImportService.ImportInput body, HttpServletRequest rq) { return imports.importLaw(body, admin(rq)); }

    /* ---- verification (3.6) ---- */
    @PostMapping("/verifications") @ResponseStatus(HttpStatus.CREATED)
    public void recordVerification(@RequestBody LawService.VerificationInput body, HttpServletRequest rq) {
        laws.recordVerification(body, CurrentUser.from(rq).require(ADMIN, VERIFIER).name());
    }
}
