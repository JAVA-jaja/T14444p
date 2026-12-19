package th.ac.ipm.auth.certificate.controller;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import th.ac.ipm.auth.certificate.model.StoredFile;
import th.ac.ipm.auth.certificate.security.CertAuthResolver;
import th.ac.ipm.auth.certificate.security.CertUserPrincipal;
import th.ac.ipm.auth.certificate.service.PrivateFileStorageService;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/files")
public class FileDownloadController {

    private final PrivateFileStorageService fileStorageService;
    private final CertAuthResolver authResolver;

    public FileDownloadController(
            PrivateFileStorageService fileStorageService,
            CertAuthResolver authResolver
    ) {
        this.fileStorageService = fileStorageService;
        this.authResolver = authResolver;
    }

    @GetMapping("/{fileId}")
    public ResponseEntity<Resource> downloadFile(
            @PathVariable String fileId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization
    ) {
        CertUserPrincipal user = authResolver.requireFarmerOrVerifier(authorization);
        StoredFile meta = fileStorageService.authorizeAndGetMeta(fileId, user);
        Resource resource = fileStorageService.loadAsResource(meta);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(meta.getContentType()));
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(meta.getOriginalName(), StandardCharsets.UTF_8)
                        .build()
        );
        return ResponseEntity.ok().headers(headers).body(resource);
    }
}
