package th.ac.ipm.application.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import th.ac.ipm.application.dto.ApplicationSaveRequest;
import th.ac.ipm.application.dto.CancelApplicationRequest;
import th.ac.ipm.application.dto.UploadedFileResponse;
import th.ac.ipm.application.model.ApplicationEntity;
import th.ac.ipm.application.service.ApplicationService;
import th.ac.ipm.application.service.FileStorageService;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {
    private final ApplicationService applicationService;
    private final FileStorageService fileStorageService;

    public ApplicationController(ApplicationService applicationService, FileStorageService fileStorageService) {
        this.applicationService = applicationService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping
    public List<ApplicationEntity> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status
    ) {
        return applicationService.list(q, type, status);
    }

    @GetMapping("/{id}")
    public ApplicationEntity getById(@PathVariable Integer id) {
        return applicationService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationEntity create(@Valid @RequestBody ApplicationSaveRequest request) {
        return applicationService.create(request);
    }

    @PutMapping("/{id}")
    public ApplicationEntity update(@PathVariable Integer id, @Valid @RequestBody ApplicationSaveRequest request) {
        return applicationService.update(id, request);
    }

    @PostMapping("/{id}/cancel")
    public ApplicationEntity cancel(@PathVariable Integer id, @RequestBody CancelApplicationRequest request) {
        return applicationService.cancel(id, request.resolvedReason());
    }

    @PostMapping("/files")
    @ResponseStatus(HttpStatus.CREATED)
    public UploadedFileResponse uploadFile(@RequestParam("file") MultipartFile file) {
        return fileStorageService.store(file);
    }

    @GetMapping("/files/{filename}")
    public ResponseEntity<Resource> serveFile(@PathVariable String filename) {
        FileStorageService.StoredFile stored = fileStorageService.load(filename);
        return ResponseEntity.ok()
                .contentType(stored.mediaType())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + stored.filename() + "\"")
                .body(stored.resource());
    }
}
