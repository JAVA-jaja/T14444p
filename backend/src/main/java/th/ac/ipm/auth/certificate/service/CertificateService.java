package th.ac.ipm.auth.certificate.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import th.ac.ipm.auth.certificate.dto.CertificateAdminPageResponse;
import th.ac.ipm.auth.certificate.dto.CertificateHistoryChainDto;
import th.ac.ipm.auth.certificate.dto.CertificateKpiDto;
import th.ac.ipm.auth.certificate.dto.CertificatePageResponse;
import th.ac.ipm.auth.certificate.dto.CertificateViewDto;
import th.ac.ipm.auth.certificate.dto.PublicCertificateDto;
import th.ac.ipm.auth.certificate.dto.RenewalDecisionRequest;
import th.ac.ipm.auth.certificate.dto.RenewalPageResponse;
import th.ac.ipm.auth.certificate.dto.RenewalPrefillDto;
import th.ac.ipm.auth.certificate.exception.CertException;
import th.ac.ipm.auth.certificate.model.Certificate;
import th.ac.ipm.auth.certificate.model.CertificateAuditLog;
import th.ac.ipm.auth.certificate.model.CertificateStatus;
import th.ac.ipm.auth.certificate.model.RenewalRequest;
import th.ac.ipm.auth.certificate.model.StoredFile;
import th.ac.ipm.auth.certificate.repository.CertificateAuditLogRepository;
import th.ac.ipm.auth.certificate.repository.CertificateRepository;
import th.ac.ipm.auth.certificate.repository.RenewalRequestRepository;
import th.ac.ipm.auth.certificate.security.CertUserPrincipal;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CertificateService {

    private final CertificateRepository certificateRepository;
    private final RenewalRequestRepository renewalRepository;
    private final CertificateAuditLogRepository auditLogRepository;
    private final CertificateStatusCalculator statusCalculator;
    private final CertificateNumberGenerator numberGenerator;
    private final PrivateFileStorageService fileStorageService;
    private final PdfQrService pdfQrService;

    public CertificateService(
            CertificateRepository certificateRepository,
            RenewalRequestRepository renewalRepository,
            CertificateAuditLogRepository auditLogRepository,
            CertificateStatusCalculator statusCalculator,
            CertificateNumberGenerator numberGenerator,
            PrivateFileStorageService fileStorageService,
            PdfQrService pdfQrService
    ) {
        this.certificateRepository = certificateRepository;
        this.renewalRepository = renewalRepository;
        this.auditLogRepository = auditLogRepository;
        this.statusCalculator = statusCalculator;
        this.numberGenerator = numberGenerator;
        this.fileStorageService = fileStorageService;
        this.pdfQrService = pdfQrService;
    }

    public PublicCertificateDto verifyPublic(String certificateNumber) {
        if (!StringUtils.hasText(certificateNumber)) {
            throw new CertException(HttpStatus.NOT_FOUND, "ไม่พบข้อมูลใบรับรองนี้");
        }
        Certificate cert = certificateRepository.findByCertificateNumber(certificateNumber.trim())
                .orElseThrow(() -> new CertException(HttpStatus.NOT_FOUND, "ไม่พบข้อมูลใบรับรองนี้"));

        CertificateStatus computed = statusCalculator.compute(cert);
        return new PublicCertificateDto(
                cert.getCertificateNumber(),
                cert.getFarmerName(),
                cert.getVarietyName(),
                cert.getIssueDate(),
                cert.getValidFrom(),
                cert.getExpiryDate(),
                computed,
                computed.getThaiLabel()
        );
    }

    public CertificatePageResponse getMyCertificates(String farmerId, String statusGroup, int page, int size) {
        List<Certificate> farmerCerts = certificateRepository.findByFarmerId(farmerId);
        List<RenewalRequest> myRenewals = renewalRepository.findByFarmerIdOrderBySubmittedAtDesc(farmerId);

        Set<String> pendingRenewalCertIds = myRenewals.stream()
                .filter(r -> "PENDING_REVIEW".equals(r.getStatus()))
                .map(RenewalRequest::getPreviousCertificateId)
                .collect(Collectors.toSet());

        Map<String, String> renewedChildByPrevId = buildRenewedChildMap(farmerCerts);

        List<CertificateViewDto> allViews = farmerCerts.stream()
                .sorted(Comparator.comparing(Certificate::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(c -> toViewDto(c, pendingRenewalCertIds.contains(c.getId()), renewedChildByPrevId.get(c.getId())))
                .toList();

        String group = StringUtils.hasText(statusGroup) ? statusGroup.trim().toUpperCase() : "ALL";
        List<CertificateViewDto> filtered = allViews.stream()
                .filter(v -> matchesStatusGroup(v.status(), group))
                .toList();

        return paginate(filtered, page, size);
    }

    public List<RenewalRequest> getMyRenewals(String farmerId) {
        return renewalRepository.findByFarmerIdOrderBySubmittedAtDesc(farmerId);
    }

    public CertificateHistoryChainDto getCertificateHistoryChain(String certificateId, CertUserPrincipal user) {
        Certificate target = findCertOr404(certificateId);
        enforceFarmerOwnershipIfFarmer(target, user);

        // Traverse backwards
        List<Certificate> chain = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        Certificate cursor = target;
        while (cursor != null && visited.add(cursor.getId())) {
            chain.add(cursor);
            String prevId = cursor.getPreviousCertificateId();
            cursor = StringUtils.hasText(prevId) ? certificateRepository.findById(prevId).orElse(null) : null;
        }
        Collections.reverse(chain);

        // Traverse forwards
        cursor = target;
        while (cursor != null) {
            Optional<Certificate> nextOpt = certificateRepository.findByPreviousCertificateId(cursor.getId());
            if (nextOpt.isEmpty() || !visited.add(nextOpt.get().getId())) {
                break;
            }
            Certificate next = nextOpt.get();
            chain.add(next);
            cursor = next;
        }

        Set<String> pendingSet = new HashSet<>();
        Map<String, String> childMap = buildRenewedChildMap(chain);
        List<RenewalRequest> chainRenewals = new ArrayList<>();
        for (Certificate c : chain) {
            List<RenewalRequest> reqs = renewalRepository.findByPreviousCertificateIdOrderBySubmittedAtDesc(c.getId());
            chainRenewals.addAll(reqs);
            if (reqs.stream().anyMatch(r -> "PENDING_REVIEW".equals(r.getStatus()))) {
                pendingSet.add(c.getId());
            }
        }

        List<CertificateViewDto> views = chain.stream()
                .map(c -> toViewDto(c, pendingSet.contains(c.getId()), childMap.get(c.getId())))
                .toList();

        return new CertificateHistoryChainDto(views, chainRenewals);
    }

    public byte[] generatePdf(String certificateId, CertUserPrincipal user) {
        Certificate cert = findCertOr404(certificateId);
        enforceFarmerOwnershipIfFarmer(cert, user);
        return pdfQrService.generateCertificatePdf(cert);
    }

    public String getCertificateNumberForDownload(String certificateId, CertUserPrincipal user) {
        Certificate cert = findCertOr404(certificateId);
        enforceFarmerOwnershipIfFarmer(cert, user);
        return cert.getCertificateNumber();
    }

    public RenewalPrefillDto getRenewalPrefill(String certificateId, CertUserPrincipal farmer) {
        Certificate cert = findCertOr404(certificateId);
        enforceFarmerOwnership(cert, farmer);
        ensureEligibleForRenewal(cert);

        CertificateStatus computed = statusCalculator.compute(cert);
        return new RenewalPrefillDto(
                cert.getId(),
                cert.getCertificateNumber(),
                cert.getFarmerName(),
                cert.getVarietyId(),
                cert.getVarietyName(),
                cert.getPlantingArea(),
                cert.getExpiryDate(),
                computed,
                computed.getThaiLabel()
        );
    }

    public RenewalRequest submitRenewal(
            String certificateId,
            String plantingArea,
            String notes,
            MultipartFile[] attachments,
            CertUserPrincipal farmer
    ) {
        Certificate cert = findCertOr404(certificateId);
        enforceFarmerOwnership(cert, farmer);
        ensureEligibleForRenewal(cert);

        if (!StringUtils.hasText(plantingArea)) {
            throw new CertException(HttpStatus.BAD_REQUEST, "กรุณากรอกข้อมูลสำคัญให้ครบถ้วน", Map.of("plantingArea", "ต้องระบุพื้นที่เพาะปลูก"));
        }

        List<StoredFile> storedFiles = fileStorageService.storeAttachments(attachments, farmer.userId(), "RENEWAL_ATTACHMENT");
        List<String> fileIds = storedFiles.stream().map(StoredFile::getId).toList();

        RenewalRequest req = new RenewalRequest();
        req.setPreviousCertificateId(cert.getId());
        req.setPreviousCertificateNumber(cert.getCertificateNumber());
        req.setFarmerId(cert.getFarmerId());
        req.setFarmerName(cert.getFarmerName());
        req.setVarietyId(cert.getVarietyId());
        req.setVarietyName(cert.getVarietyName());
        req.setPlantingArea(plantingArea.trim());
        req.setNotes(StringUtils.hasText(notes) ? notes.trim() : null);
        req.setAttachmentFileIds(fileIds);
        req.setStatus("PENDING_REVIEW");
        req.setSubmittedAt(Instant.now());

        return renewalRepository.save(req);
    }

    public CertificateAdminPageResponse getAdminCertificates(String search, String statusFilter, int page, int size) {
        List<Certificate> allCerts = certificateRepository.findAll();
        Set<String> pendingRenewalCertIds = renewalRepository.findByStatus("PENDING_REVIEW").stream()
                .map(RenewalRequest::getPreviousCertificateId)
                .collect(Collectors.toSet());
        Map<String, String> renewedChildByPrevId = buildRenewedChildMap(allCerts);

        List<CertificateViewDto> allViews = allCerts.stream()
                .sorted(Comparator.comparing(Certificate::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(c -> toViewDto(c, pendingRenewalCertIds.contains(c.getId()), renewedChildByPrevId.get(c.getId())))
                .toList();

        // นิยาม KPI: expiringOrPending = ใกล้หมดอายุ หรือ มีคำร้องรอพิจารณา (ไม่นับซ้ำ)
        long total = allViews.size();
        long expiringOrPending = allViews.stream()
                .filter(v -> v.status() == CertificateStatus.EXPIRING_SOON || v.hasPendingRenewal())
                .count();
        long suspendedOrRevoked = allViews.stream()
                .filter(v -> v.status() == CertificateStatus.SUSPENDED
                        || v.status() == CertificateStatus.REVOCATION_PENDING
                        || v.status() == CertificateStatus.REVOKED)
                .count();

        String q = StringUtils.hasText(search) ? search.trim().toLowerCase() : "";
        String sf = StringUtils.hasText(statusFilter) ? statusFilter.trim().toUpperCase() : "";

        List<CertificateViewDto> filtered = allViews.stream()
                .filter(v -> q.isEmpty()
                        || containsIgnoreCase(v.certificateNumber(), q)
                        || containsIgnoreCase(v.farmerName(), q)
                        || containsIgnoreCase(v.varietyName(), q))
                .filter(v -> sf.isEmpty() || v.status().name().equals(sf))
                .toList();

        CertificatePageResponse paged = paginate(filtered, page, size);
        return new CertificateAdminPageResponse(
                new CertificateKpiDto(total, expiringOrPending, suspendedOrRevoked),
                paged.items(),
                paged.page(),
                paged.size(),
                paged.total()
        );
    }

    public RenewalPageResponse getAdminRenewals(String statusFilter, int page, int size) {
        List<RenewalRequest> all = StringUtils.hasText(statusFilter)
                ? renewalRepository.findByStatus(statusFilter.trim().toUpperCase())
                : renewalRepository.findAll();

        List<RenewalRequest> sorted = all.stream()
                .sorted(Comparator.comparing(RenewalRequest::getSubmittedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        int safePage = Math.max(1, page);
        int safeSize = Math.min(100, Math.max(1, size));
        int fromIdx = Math.min((safePage - 1) * safeSize, sorted.size());
        int toIdx = Math.min(fromIdx + safeSize, sorted.size());

        return new RenewalPageResponse(sorted.subList(fromIdx, toIdx), safePage, safeSize, sorted.size());
    }

    public RenewalRequest decideRenewal(String renewalId, RenewalDecisionRequest req, CertUserPrincipal officer) {
        RenewalRequest renewal = renewalRepository.findById(renewalId)
                .orElseThrow(() -> new CertException(HttpStatus.NOT_FOUND, "ไม่พบคำร้องขอต่ออายุนี้"));

        if (!"PENDING_REVIEW".equals(renewal.getStatus())) {
            throw new CertException(HttpStatus.CONFLICT, "สถานะปัจจุบันไม่สามารถดำเนินการนี้ได้");
        }

        String decision = req.decision().trim().toUpperCase();
        Instant now = Instant.now();

        if ("REJECT".equals(decision)) {
            if (!StringUtils.hasText(req.reason())) {
                throw new CertException(HttpStatus.BAD_REQUEST, "กรุณาระบุเหตุผลการไม่อนุมัติคำร้อง");
            }
            renewal.setStatus("REJECTED");
            renewal.setReviewedBy(officer.userId());
            renewal.setReviewedAt(now);
            renewal.setReviewReason(req.reason().trim());
            return renewalRepository.save(renewal);
        }

        if (!"APPROVE".equals(decision)) {
            throw new CertException(HttpStatus.BAD_REQUEST, "ผลการพิจารณาต้องเป็น APPROVE หรือ REJECT");
        }

        Certificate original = findCertOr404(renewal.getPreviousCertificateId());
        if (original.getStatus() == CertificateStatus.SUSPENDED
                || original.getStatus() == CertificateStatus.REVOCATION_PENDING
                || original.getStatus() == CertificateStatus.REVOKED) {
            throw new CertException(HttpStatus.CONFLICT, "สถานะปัจจุบันไม่สามารถดำเนินการนี้ได้");
        }
        if (certificateRepository.existsByPreviousCertificateId(original.getId())) {
            throw new CertException(HttpStatus.CONFLICT, "สถานะปัจจุบันไม่สามารถดำเนินการนี้ได้");
        }

        LocalDate today = statusCalculator.today();
        LocalDate validFrom = (original.getExpiryDate() != null && !original.getExpiryDate().isBefore(today))
                ? original.getExpiryDate().plusDays(1)
                : today;

        if (req.expiryDate() == null || req.expiryDate().isBefore(validFrom)) {
            throw new CertException(HttpStatus.BAD_REQUEST, "วันหมดอายุใหม่ต้องไม่น้อยกว่าวันเริ่มรับรองต่อเนื่อง");
        }

        String newCertNumber = numberGenerator.nextNumber();
        Certificate renewed = new Certificate();
        renewed.setCertificateNumber(newCertNumber);
        renewed.setCertificateType(original.getCertificateType());
        renewed.setApplicationId(null); // ใบต่ออายุไม่มี applicationId ตามหัวข้อ 4.0 และ 4.3
        renewed.setFarmerId(original.getFarmerId());
        renewed.setFarmerName(original.getFarmerName());
        renewed.setVarietyId(original.getVarietyId());
        renewed.setVarietyName(original.getVarietyName());
        renewed.setPlantingArea(renewal.getPlantingArea());
        renewed.setStatus(CertificateStatus.ACTIVE);
        renewed.setIssueDate(today);
        renewed.setValidFrom(validFrom);
        renewed.setExpiryDate(req.expiryDate());
        renewed.setPreviousCertificateId(original.getId());
        renewed.setQrUrl(pdfQrService.buildVerifyUrl(newCertNumber));
        renewed.setUpdatedAt(now);

        Certificate savedRenewed = certificateRepository.save(renewed);
        savedRenewed.setPdfUrl("/api/v1/certificates/" + savedRenewed.getId() + "/pdf");
        savedRenewed = certificateRepository.save(savedRenewed);

        renewal.setStatus("APPROVED");
        renewal.setReviewedBy(officer.userId());
        renewal.setReviewedAt(now);
        renewal.setReviewReason(StringUtils.hasText(req.reason()) ? req.reason().trim() : "อนุมัติต่ออายุใบรับรอง");
        renewal.setNewCertificateId(savedRenewed.getId());
        RenewalRequest savedRenewal = renewalRepository.save(renewal);

        CertificateAuditLog renewLog = new CertificateAuditLog();
        renewLog.setCertificateId(original.getId());
        renewLog.setOfficerId(officer.userId());
        renewLog.setOfficerName(officer.name());
        renewLog.setAction("RENEW");
        renewLog.setReason("อนุมัติต่ออายุออกใบใหม่เลขที่ " + savedRenewed.getCertificateNumber());
        renewLog.setTimestamp(now);
        auditLogRepository.save(renewLog);

        CertificateAuditLog issueLog = new CertificateAuditLog();
        issueLog.setCertificateId(savedRenewed.getId());
        issueLog.setOfficerId(officer.userId());
        issueLog.setOfficerName(officer.name());
        issueLog.setAction("ISSUE");
        issueLog.setReason("ออกใบรับรองต่อเนื่องจากเลขที่ " + original.getCertificateNumber());
        issueLog.setTimestamp(now);
        auditLogRepository.save(issueLog);

        return savedRenewal;
    }

    public CertificateViewDto applyStatusAction(
            String certificateId,
            String action,
            String reason,
            MultipartFile evidence,
            CertUserPrincipal officer
    ) {
        if (!StringUtils.hasText(reason) || evidence == null || evidence.isEmpty()) {
            throw new CertException(HttpStatus.BAD_REQUEST, "กรุณาระบุเหตุผลและแนบหลักฐานประกอบให้ครบถ้วน");
        }

        Certificate cert = findCertOr404(certificateId);
        String act = StringUtils.hasText(action) ? action.trim().toUpperCase() : "";
        CertificateStatus currentStored = cert.getStatus();
        CertificateStatus nextStored = resolveStatusTransition(currentStored, act);

        StoredFile storedEvidence = fileStorageService.storeSingle(evidence, officer.userId(), "REVOKE_EVIDENCE");
        Instant now = Instant.now();

        cert.setStatus(nextStored);
        cert.setRevokeReason(reason.trim());
        cert.setEvidenceFileId(storedEvidence.getId());
        cert.setUpdatedAt(now);
        Certificate saved = certificateRepository.save(cert);

        CertificateAuditLog log = new CertificateAuditLog();
        log.setCertificateId(saved.getId());
        log.setOfficerId(officer.userId());
        log.setOfficerName(officer.name());
        log.setAction(act);
        log.setReason(reason.trim());
        log.setEvidenceFileId(storedEvidence.getId());
        log.setTimestamp(now);
        auditLogRepository.save(log);

        boolean hasPending = renewalRepository.existsByPreviousCertificateIdAndStatus(saved.getId(), "PENDING_REVIEW");
        String renewedChildId = certificateRepository.findByPreviousCertificateId(saved.getId()).map(Certificate::getId).orElse(null);
        return toViewDto(saved, hasPending, renewedChildId);
    }

    public List<CertificateAuditLog> getAuditLogs(String certificateId) {
        findCertOr404(certificateId);
        return auditLogRepository.findByCertificateIdOrderByTimestampDesc(certificateId);
    }

    private CertificateStatus resolveStatusTransition(CertificateStatus stored, String action) {
        return switch (action) {
            case "SUSPEND" -> {
                if (stored != CertificateStatus.ACTIVE) {
                    throw new CertException(HttpStatus.CONFLICT, "สถานะปัจจุบันไม่สามารถดำเนินการนี้ได้");
                }
                yield CertificateStatus.SUSPENDED;
            }
            case "PROPOSE_REVOKE" -> {
                if (stored != CertificateStatus.ACTIVE && stored != CertificateStatus.SUSPENDED) {
                    throw new CertException(HttpStatus.CONFLICT, "สถานะปัจจุบันไม่สามารถดำเนินการนี้ได้");
                }
                yield CertificateStatus.REVOCATION_PENDING;
            }
            case "REVOKE" -> {
                if (stored != CertificateStatus.ACTIVE
                        && stored != CertificateStatus.SUSPENDED
                        && stored != CertificateStatus.REVOCATION_PENDING) {
                    throw new CertException(HttpStatus.CONFLICT, "สถานะปัจจุบันไม่สามารถดำเนินการนี้ได้");
                }
                yield CertificateStatus.REVOKED;
            }
            default -> throw new CertException(HttpStatus.BAD_REQUEST, "ประเภทการดำเนินการไม่ถูกต้อง");
        };
    }

    private void ensureEligibleForRenewal(Certificate cert) {
        CertificateStatus computed = statusCalculator.compute(cert);
        if (computed != CertificateStatus.ACTIVE
                && computed != CertificateStatus.EXPIRING_SOON
                && computed != CertificateStatus.EXPIRED) {
            throw new CertException(HttpStatus.CONFLICT, "สถานะปัจจุบันไม่สามารถดำเนินการนี้ได้");
        }
        if (renewalRepository.existsByPreviousCertificateIdAndStatus(cert.getId(), "PENDING_REVIEW")) {
            throw new CertException(HttpStatus.CONFLICT, "ใบรับรองนี้มีคำร้องต่ออายุที่รอพิจารณาแล้ว");
        }
        if (certificateRepository.existsByPreviousCertificateId(cert.getId())) {
            throw new CertException(HttpStatus.CONFLICT, "สถานะปัจจุบันไม่สามารถดำเนินการนี้ได้");
        }
    }

    private Certificate findCertOr404(String id) {
        return certificateRepository.findById(id)
                .orElseThrow(() -> new CertException(HttpStatus.NOT_FOUND, "ไม่พบข้อมูลใบรับรองนี้"));
    }

    private void enforceFarmerOwnership(Certificate cert, CertUserPrincipal farmer) {
        if (!farmer.userId().equals(cert.getFarmerId())) {
            throw new CertException(HttpStatus.FORBIDDEN, "ไม่มีสิทธิ์เข้าถึงใบรับรองของเกษตรกรท่านอื่น");
        }
    }

    private void enforceFarmerOwnershipIfFarmer(Certificate cert, CertUserPrincipal user) {
        if (user.isFarmer() && !user.userId().equals(cert.getFarmerId())) {
            throw new CertException(HttpStatus.FORBIDDEN, "ไม่มีสิทธิ์เข้าถึงใบรับรองของเกษตรกรท่านอื่น");
        }
    }

    private Map<String, String> buildRenewedChildMap(List<Certificate> certs) {
        Map<String, String> map = new HashMap<>();
        for (Certificate c : certs) {
            if (StringUtils.hasText(c.getPreviousCertificateId())) {
                map.put(c.getPreviousCertificateId(), c.getId());
            }
        }
        return map;
    }

    private CertificateViewDto toViewDto(Certificate c, boolean hasPendingRenewal, String renewedChildId) {
        CertificateStatus computed = statusCalculator.compute(c);
        boolean hasRenewedChild = StringUtils.hasText(renewedChildId)
                || certificateRepository.existsByPreviousCertificateId(c.getId());
        boolean statusEligible = computed == CertificateStatus.ACTIVE
                || computed == CertificateStatus.EXPIRING_SOON
                || computed == CertificateStatus.EXPIRED;
        boolean canRenew = statusEligible && !hasPendingRenewal && !hasRenewedChild;

        return new CertificateViewDto(
                c.getId(),
                c.getCertificateNumber(),
                c.getCertificateType(),
                c.getApplicationId(),
                c.getFarmerId(),
                c.getFarmerName(),
                c.getVarietyId(),
                c.getVarietyName(),
                c.getPlantingArea(),
                computed,
                computed.getThaiLabel(),
                c.getStatus(),
                c.getIssueDate(),
                c.getValidFrom(),
                c.getExpiryDate(),
                c.getPreviousCertificateId(),
                c.getRevokeReason(),
                c.getEvidenceFileId(),
                c.getPdfUrl() != null ? c.getPdfUrl() : "/api/v1/certificates/" + c.getId() + "/pdf",
                c.getQrUrl() != null ? c.getQrUrl() : pdfQrService.buildVerifyUrl(c.getCertificateNumber()),
                canRenew,
                hasPendingRenewal,
                hasRenewedChild,
                renewedChildId,
                c.getUpdatedAt(),
                c.getVersion()
        );
    }

    private boolean matchesStatusGroup(CertificateStatus status, String group) {
        return switch (group) {
            case "ACTIVE" -> status == CertificateStatus.ACTIVE || status == CertificateStatus.NOT_YET_VALID;
            case "EXPIRING_SOON" -> status == CertificateStatus.EXPIRING_SOON;
            case "INACTIVE" -> status == CertificateStatus.EXPIRED
                    || status == CertificateStatus.SUSPENDED
                    || status == CertificateStatus.REVOCATION_PENDING
                    || status == CertificateStatus.REVOKED;
            default -> true;
        };
    }

    private CertificatePageResponse paginate(List<CertificateViewDto> list, int page, int size) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(100, Math.max(1, size));
        int fromIdx = Math.min((safePage - 1) * safeSize, list.size());
        int toIdx = Math.min(fromIdx + safeSize, list.size());
        return new CertificatePageResponse(list.subList(fromIdx, toIdx), safePage, safeSize, list.size());
    }

    private boolean containsIgnoreCase(String value, String q) {
        return value != null && value.toLowerCase().contains(q);
    }
}
