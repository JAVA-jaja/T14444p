package th.ac.ipm.auth.checklist;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import th.ac.ipm.auth.checklist.ChecklistData.Checklist;
import th.ac.ipm.auth.checklist.ChecklistData.Template;
import th.ac.ipm.auth.platform.CurrentUser;

@RestController
@RequestMapping("/api/checklists")
public class ChecklistController {
    private final ChecklistService service;
    private final ChecklistFiles files;

    public ChecklistController(ChecklistService service, ChecklistFiles files) {
        this.service = service;
        this.files = files;
    }

    private static CurrentUser admin(HttpServletRequest r) { return CurrentUser.from(r).require(CurrentUser.ADMIN); }
    private static String farmer(HttpServletRequest r) { return CurrentUser.from(r).require(CurrentUser.FARMER).name(); }

    @GetMapping("/templates")
    public List<Template> templates(HttpServletRequest request) {
        CurrentUser user = CurrentUser.from(request).require(CurrentUser.ADMIN, CurrentUser.FARMER);
        return service.templates(user.has(CurrentUser.ADMIN));
    }

    @PostMapping("/templates")
    @ResponseStatus(HttpStatus.CREATED)
    public Template createTemplate(@RequestBody ChecklistService.TemplateInput input, HttpServletRequest request) {
        return service.createTemplate(input, admin(request).name());
    }

    @PatchMapping("/templates/{id}/active")
    public Template active(@PathVariable String id, @RequestBody ActiveInput input, HttpServletRequest request) {
        admin(request);
        return service.setActive(id, input.active());
    }

    @PostMapping("/templates/{id}/items/{itemId}/sample")
    public Template sample(@PathVariable String id, @PathVariable String itemId,
                           @RequestPart("file") MultipartFile file, HttpServletRequest request) {
        admin(request);
        return service.sample(id, itemId, file);
    }

    @GetMapping("/templates/{id}/items/{itemId}/sample")
    public ResponseEntity<Resource> downloadTemplateSample(@PathVariable String id, @PathVariable String itemId, HttpServletRequest request) {
        CurrentUser user = CurrentUser.from(request).require(CurrentUser.ADMIN, CurrentUser.FARMER);
        return files.download(service.templateSample(id, itemId, user.has(CurrentUser.ADMIN)));
    }

    @GetMapping
    public List<Checklist> mine(HttpServletRequest request) { return service.mine(farmer(request)); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Checklist create(@RequestBody ChecklistService.ChecklistInput input, HttpServletRequest request) {
        return service.create(farmer(request), input);
    }

    @GetMapping("/{id}")
    public Checklist one(@PathVariable String id, HttpServletRequest request) { return service.get(farmer(request), id); }

    @PatchMapping("/{id}/items/{itemId}")
    public Checklist check(@PathVariable String id, @PathVariable String itemId, @RequestBody CheckInput input, HttpServletRequest request) {
        return service.check(farmer(request), id, itemId, input.checked());
    }

    @PostMapping("/{id}/items/{itemId}/file")
    public Checklist upload(@PathVariable String id, @PathVariable String itemId,
                            @RequestPart("file") MultipartFile file, HttpServletRequest request) {
        return service.upload(farmer(request), id, itemId, file);
    }

    @DeleteMapping("/{id}/items/{itemId}/file")
    public Checklist remove(@PathVariable String id, @PathVariable String itemId, HttpServletRequest request) {
        return service.removeFile(farmer(request), id, itemId);
    }

    @GetMapping("/{id}/items/{itemId}/file")
    public ResponseEntity<Resource> download(@PathVariable String id, @PathVariable String itemId, HttpServletRequest request) {
        var item = service.item(service.get(farmer(request), id), itemId);
        return files.download(item.fileId);
    }

    @GetMapping("/{id}/items/{itemId}/sample")
    public ResponseEntity<Resource> downloadSample(@PathVariable String id, @PathVariable String itemId, HttpServletRequest request) {
        var item = service.item(service.get(farmer(request), id), itemId);
        return files.download(item.sampleFileId);
    }

    public record ActiveInput(boolean active) { }
    public record CheckInput(boolean checked) { }
}
