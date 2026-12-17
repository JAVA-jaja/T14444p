package th.ac.ipm.auth.certificate.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import th.ac.ipm.auth.certificate.dto.CertificateAdminPageResponse;
import th.ac.ipm.auth.certificate.dto.CertificateHistoryChainDto;
import th.ac.ipm.auth.certificate.dto.CertificatePageResponse;
import th.ac.ipm.auth.certificate.dto.CertificateViewDto;
import th.ac.ipm.auth.certificate.dto.PublicCertificateDto;
import th.ac.ipm.auth.certificate.dto.RenewalDecisionRequest;
import th.ac.ipm.auth.certificate.dto.RenewalPageResponse;
import th.ac.ipm.auth.certificate.dto.RenewalPrefillDto;
import th.ac.ipm.auth.certificate.model.CertificateAuditLog;
import th.ac.ipm.auth.certificate.model.RenewalRequest;
import th.ac.ipm.auth.certificate.security.CertAuthResolver;
import th.ac.ipm.auth.certificate.security.CertUserPrincipal;
import th.ac.ipm.auth.certificate.security.VerifyRateLimiter;
import th.ac.ipm.auth.certificate.service.CertificateService;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1/certificates")
public class CertificateController {

    private final CertificateService certificateService;
    private final CertAuthResolver authResolver;
    private final VerifyRateLimiter verifyRateLimiter;

    public CertificateController(
            CertificateService certificateService,
            CertAuthResolver authResolver,
            VerifyRateLimiter verifyRateLimiter
    ) {
        this.certificateService = certificateService;
        this.authResolver = authResolver;
        this.verifyRateLimiter = verifyRateLimiter;
    }

    @GetMapping("/verify/{number}")
    public ResponseEntity<PublicCertificateDto> verifyPublic(
            @PathVariable String number,
            HttpServletRequest servletRequest
    ) {
        verifyRateLimiter.checkAllowed(servletRequest.getRemoteAddr());
        return ResponseEntity.ok(certificateService.verifyPublic(number));
    }

    @GetMapping("/my")
    public ResponseEntity<CertificatePageResponse> getMyCertificates(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(required = false) String statusGroup,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        CertUserPrincipal farmer = authResolver.requireFarmer(authorization);
        return ResponseEntity.ok(certificateService.getMyCertificates(farmer.userId(), statusGroup, page, size));
    }

    @GetMapping("/my/renewals")
    public ResponseEntity<List<RenewalRequest>> getMyRenewals(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization
    ) {
        CertUserPrincipal farmer = authResolver.requireFarmer(authorization);
        return ResponseEntity.ok(certificateService.getMyRenewals(farmer.userId()));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<CertificateHistoryChainDto> getHistoryChain(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization
    ) {
        CertUserPrincipal user = authResolver.requireFarmerOrVerifier(authorization);
        return ResponseEntity.ok(certificateService.getCertificateHistoryChain(id, user));
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadPdf(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization
    ) {
        CertUserPrincipal user = authResolver.requireFarmerOrVerifier(authorization);
        String certNumber = certificateService.getCertificateNumberForDownload(id, user);
        byte[] pdfBytes = certificateService.generatePdf(id, user);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(certNumber + ".pdf", StandardCharsets.UTF_8)
                        .build()
        );
        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }

    @GetMapping("/{id}/renewal-prefill")
    public ResponseEntity<RenewalPrefillDto> getRenewalPrefill(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization
    ) {
        CertUserPrincipal farmer = authResolver.requireFarmer(authorization);
        return ResponseEntity.ok(certificateService.getRenewalPrefill(id, farmer));
    }

    @PostMapping(value = "/{id}/renew", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<RenewalRequest> submitRenewal(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam("plantingArea") String plantingArea,
            @RequestParam(value = "notes", required = false) String notes,
            @RequestPart(value = "attachments", required = false) MultipartFile[] attachments
    ) {
        CertUserPrincipal farmer = authResolver.requireFarmer(authorization);
        RenewalRequest created = certificateService.submitRenewal(id, plantingArea, notes, attachments, farmer);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/admin")
    public ResponseEntity<CertificateAdminPageResponse> getAdminCertificates(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        authResolver.requireVerifier(authorization);
        return ResponseEntity.ok(certificateService.getAdminCertificates(search, status, page, size));
    }

    @GetMapping("/renewals")
    public ResponseEntity<RenewalPageResponse> getAdminRenewals(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        authResolver.requireVerifier(authorization);
        return ResponseEntity.ok(certificateService.getAdminRenewals(status, page, size));
    }

    @PostMapping("/renewals/{id}/decision")
    public ResponseEntity<RenewalRequest> decideRenewal(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody RenewalDecisionRequest request
    ) {
        CertUserPrincipal officer = authResolver.requireVerifier(authorization);
        return ResponseEntity.ok(certificateService.decideRenewal(id, request, officer));
    }

    @PostMapping(value = "/{id}/status-action", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CertificateViewDto> applyStatusAction(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam("action") String action,
            @RequestParam("reason") String reason,
            @RequestPart("evidence") MultipartFile evidence
    ) {
        CertUserPrincipal officer = authResolver.requireVerifier(authorization);
        return ResponseEntity.ok(certificateService.applyStatusAction(id, action, reason, evidence, officer));
    }

    @GetMapping("/{id}/audit-logs")
    public ResponseEntity<List<CertificateAuditLog>> getAuditLogs(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization
    ) {
        authResolver.requireVerifier(authorization);
        return ResponseEntity.ok(certificateService.getAuditLogs(id));
    }
}
