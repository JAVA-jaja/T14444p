package th.ac.ipm.auth.plantcheck.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import th.ac.ipm.auth.plantcheck.model.Applicability;
import th.ac.ipm.auth.plantcheck.model.RequiredDocument;
import th.ac.ipm.auth.plantcheck.service.AdminService;
import th.ac.ipm.auth.platform.CurrentUser;

/** Administrator API of ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม (U8–U13, permission plant.manage). */
@RestController
@RequestMapping("/api/plant-check")
public class PlantAdminController {
    private final AdminService service;

    public PlantAdminController(AdminService service) { this.service = service; }

    private static CurrentUser admin(HttpServletRequest request) { return CurrentUser.from(request).require(CurrentUser.ADMIN); }

    @GetMapping("/admin/summary")
    public Map<String, Object> summary(HttpServletRequest rq) { admin(rq); return service.summary(); }

    /* U8 */
    @GetMapping("/requirements")
    public List<Map<String, Object>> list(HttpServletRequest rq) { admin(rq); return service.list(); }

    @GetMapping("/requirements/drafts")
    public List<Map<String, Object>> drafts(HttpServletRequest rq) { admin(rq); return service.drafts(); }

    @GetMapping("/requirements/{id}")
    public Map<String, Object> get(@PathVariable String id, HttpServletRequest rq) { admin(rq); return service.get(id); }

    @PostMapping("/requirements")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(@RequestBody AdminService.DraftFields body, HttpServletRequest rq) { return service.create(body, admin(rq).name()); }

    /* U12 */
    @PostMapping("/requirements/{id}/versions")
    public Map<String, Object> createDraft(@PathVariable String id, HttpServletRequest rq) { return service.createDraft(id, admin(rq).name()); }

    @PutMapping("/requirements/{id}/versions/draft")
    public Map<String, Object> updateDraft(@PathVariable String id, @RequestBody AdminService.DraftFields body, HttpServletRequest rq) {
        admin(rq); return service.updateDraft(id, body);
    }

    @DeleteMapping("/requirements/{id}/versions/draft")
    public Map<String, Object> discardDraft(@PathVariable String id, HttpServletRequest rq) { admin(rq); return service.discardDraft(id); }

    /* U9 · U10 · U11 (on the draft) */
    @PutMapping("/requirements/{id}/versions/draft/applicability")
    public Map<String, Object> applicability(@PathVariable String id, @RequestBody List<Applicability> rows, HttpServletRequest rq) {
        admin(rq); return service.updateApplicability(id, rows);
    }

    @PutMapping("/requirements/{id}/versions/draft/documents")
    public Map<String, Object> documents(@PathVariable String id, @RequestBody List<RequiredDocument> docs, HttpServletRequest rq) {
        admin(rq); return service.updateDocuments(id, docs);
    }

    @PutMapping("/requirements/{id}/versions/draft/references")
    public Map<String, Object> references(@PathVariable String id, @RequestBody List<String> ids, HttpServletRequest rq) {
        admin(rq); return service.updateRequirementReferences(id, ids);
    }

    /* U13: review (DRAFT → REVIEWED), then publish (REVIEWED → PUBLISHED) */
    @PostMapping("/requirements/{id}/versions/draft/review")
    public Map<String, Object> review(@PathVariable String id, HttpServletRequest rq) { admin(rq); return service.review(id); }

    @PostMapping("/requirements/{id}/versions/draft/publish")
    public Map<String, Object> publish(@PathVariable String id, HttpServletRequest rq) { return service.publish(id, admin(rq).name()); }

    /* U12: last day of use of the current version ({ endsOn, note }; no endsOn = take the end date away) */
    @PutMapping("/requirements/{id}/end")
    public Map<String, Object> setEnd(@PathVariable String id, @RequestBody AdminService.EndInput body, HttpServletRequest rq) {
        return service.setEnd(id, body, admin(rq).name());
    }

    /* A cited law changed after publishing: the Admin confirms the version in use is not affected. */
    @PostMapping("/requirements/{id}/law-alerts/reviewed")
    public Map<String, Object> lawChangesReviewed(@PathVariable String id, HttpServletRequest rq) {
        return service.confirmLawChangesReviewed(id, admin(rq).name());
    }

    /* U11: legal reference list */
    @GetMapping("/legal-references")
    public List<Map<String, Object>> listReferences(HttpServletRequest rq) { admin(rq); return service.listReferences(); }

    @PostMapping("/legal-references")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createReference(@RequestBody AdminService.ReferenceInput body, HttpServletRequest rq) {
        admin(rq); return service.createReference(body);
    }

    @PutMapping("/legal-references/{id}")
    public Map<String, Object> updateReference(@PathVariable String id, @RequestBody AdminService.ReferenceInput body, HttpServletRequest rq) {
        admin(rq); return service.updateReference(id, body);
    }
}
