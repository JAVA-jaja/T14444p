package th.ac.ipm.application.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.application.dto.ApplicationSaveRequest;
import th.ac.ipm.application.model.ApplicantInfo;
import th.ac.ipm.application.model.ApplicationDocumentItem;
import th.ac.ipm.application.model.ApplicationEntity;
import th.ac.ipm.application.model.ApplicationStatusLog;
import th.ac.ipm.application.model.PlantVarietyDetail;
import th.ac.ipm.application.repository.ApplicationRepository;

/** Business logic & state transitions for System 3 (Application & Registration Submission). */
@Service
public class ApplicationService {
    private static final Set<String> VALID_TYPES = Set.of(
            "NEW_VARIETY_REGISTRATION",
            "VARIETY_CERTIFICATION",
            "PROPAGATION_LICENSE",
            "ขึ้นทะเบียนพันธุ์พืชใหม่",
            "ขอรับรองพันธุ์พืชพื้นเมืองเฉพาะถิ่น",
            "ขอรับรองพันธุ์พืชป่า",
            "ขอต่ออายุใบสำคัญการขึ้นทะเบียน"
    );
    private static final Set<String> EDITABLE_STATUSES = Set.of("DRAFT", "NEED_REVISION");
    private static final Set<String> CANCELLABLE_STATUSES = Set.of("DRAFT", "SUBMITTED", "UNDER_REVIEW", "NEED_REVISION", "RESUBMITTED");

    private final ApplicationRepository repository;
    private final SequenceGeneratorService sequences;

    public ApplicationService(ApplicationRepository repository, SequenceGeneratorService sequences) {
        this.repository = repository;
        this.sequences = sequences;
    }

    public List<ApplicationEntity> list(String q, String type, String status) {
        String query = q != null ? q.trim().toLowerCase(Locale.ROOT) : "";
        return repository.findAllByOrderByUpdatedAtDesc().stream()
                .filter(app -> type == null || type.isBlank() || type.equals(app.getApplicationType()))
                .filter(app -> status == null || status.isBlank() || status.equals(app.getCurrentStatus()))
                .filter(app -> query.isEmpty() || matchesQuery(app, query))
                .toList();
    }

    public ApplicationEntity getById(Integer applicationId) {
        return repository.findByApplicationId(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ไม่พบข้อมูลใบคำขอที่ระบุ"));
    }

    public ApplicationEntity create(ApplicationSaveRequest req) {
        validateType(req.getApplicationType());
        if (req.isSubmitNow()) {
            validateCompleteness(req);
        }

        int appId = sequences.nextSequence("application_id");
        int detailId = sequences.nextSequence("detail_id");
        int applicantId = resolveApplicantId(req);
        Instant now = Instant.now();
        String initialStatus = req.isSubmitNow() ? "SUBMITTED" : "DRAFT";

        ApplicationEntity entity = new ApplicationEntity();
        entity.setApplicationId(appId);
        entity.setApplicationNo(formatApplicationNo(appId, now));
        entity.setApplicantId(applicantId);
        entity.setApplicant(normalizeApplicant(req.getApplicant(), applicantId));
        entity.setApplicationType(req.getApplicationType());
        entity.setCurrentStatus(initialStatus);
        entity.setCancelReason("");
        entity.setCreatedAt(now);
        entity.setSubmittedAt(req.isSubmitNow() ? now : null);
        entity.setUpdatedAt(now);
        entity.setPlantVarietyDetail(normalizeDetail(req.getPlantVarietyDetail(), detailId, appId));
        entity.setDocuments(normalizeDocuments(req.getDocuments(), appId, Map.of(), now));

        List<ApplicationStatusLog> logs = new ArrayList<>();
        logs.add(new ApplicationStatusLog(
                sequences.nextSequence("log_id"),
                appId,
                "-",
                "DRAFT",
                applicantId,
                "สร้างร่างคำขอใหม่",
                now
        ));
        if (req.isSubmitNow()) {
            logs.add(new ApplicationStatusLog(
                    sequences.nextSequence("log_id"),
                    appId,
                    "DRAFT",
                    "SUBMITTED",
                    applicantId,
                    "ยื่นคำขอและส่งเอกสารประกอบเข้าสู่ระบบตรวจสอบ",
                    now
            ));
        }
        entity.setStatusLogs(logs);

        return repository.save(entity);
    }

    public ApplicationEntity update(Integer applicationId, ApplicationSaveRequest req) {
        ApplicationEntity existing = getById(applicationId);
        if (!EDITABLE_STATUSES.contains(existing.getCurrentStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "คำขออยู่ในสถานะที่ไม่สามารถแก้ไขได้");
        }
        validateType(req.getApplicationType());
        if (req.isSubmitNow()) {
            validateCompleteness(req);
        }

        Instant now = Instant.now();
        boolean wasRevision = "NEED_REVISION".equals(existing.getCurrentStatus());
        int applicantId = req.getApplicantId() != null ? req.getApplicantId() : existing.getApplicantId();

        Map<Integer, ApplicationDocumentItem> oldDocById = existing.getDocuments().stream()
                .filter(d -> d.getDocumentId() != null)
                .collect(Collectors.toMap(ApplicationDocumentItem::getDocumentId, Function.identity(), (a, b) -> a));

        List<ApplicationDocumentItem> updatedDocs = normalizeDocuments(req.getDocuments(), applicationId, oldDocById, now);

        if (req.isSubmitNow()) {
            boolean hasRejected = updatedDocs.stream().anyMatch(d -> "REJECTED".equals(d.getVerifyStatus()));
            if (hasRejected) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "ยังมีเอกสารที่ไม่ผ่านการตรวจสอบ กรุณาอัปโหลดไฟล์ใหม่ทับไฟล์เดิมก่อนส่งคำขอ"
                );
            }
        }

        String nextStatus = req.isSubmitNow()
                ? (wasRevision ? "RESUBMITTED" : "SUBMITTED")
                : existing.getCurrentStatus();

        existing.setApplicationType(req.getApplicationType());
        existing.setApplicantId(applicantId);
        existing.setApplicant(normalizeApplicant(req.getApplicant(), applicantId));
        existing.setCurrentStatus(nextStatus);
        if (req.isSubmitNow() && existing.getSubmittedAt() == null) {
            existing.setSubmittedAt(now);
        }
        existing.setUpdatedAt(now);

        int detailId = existing.getPlantVarietyDetail() != null && existing.getPlantVarietyDetail().getDetailId() != null
                ? existing.getPlantVarietyDetail().getDetailId()
                : sequences.nextSequence("detail_id");
        existing.setPlantVarietyDetail(normalizeDetail(req.getPlantVarietyDetail(), detailId, applicationId));
        existing.setDocuments(updatedDocs);

        List<ApplicationStatusLog> logs = new ArrayList<>(existing.getStatusLogs());
        String actorName = existing.getApplicant() != null && existing.getApplicant().getFullName() != null
                ? existing.getApplicant().getFullName()
                : "ผู้ยื่นคำขอ";
        String remark;
        if (req.isSubmitNow()) {
            remark = wasRevision
                    ? "ผู้ยื่น (" + actorName + ") แก้ไขข้อมูลและอัปโหลดเอกสารใหม่เรียบร้อยแล้ว ส่งกลับให้เจ้าหน้าที่ตรวจซ้ำ"
                    : "ยืนยันการส่งคำขอเข้าสู่ระบบตรวจสอบ";
        } else {
            remark = "บันทึกร่างการแก้ไขข้อมูลคำขอ";
        }

        logs.add(new ApplicationStatusLog(
                sequences.nextSequence("log_id"),
                applicationId,
                wasRevision && !req.isSubmitNow() ? "NEED_REVISION" : (req.isSubmitNow() ? (wasRevision ? "NEED_REVISION" : "DRAFT") : "DRAFT"),
                nextStatus,
                applicantId,
                remark,
                now
        ));
        existing.setStatusLogs(logs);

        return repository.save(existing);
    }

    public ApplicationEntity cancel(Integer applicationId, String cancelReason) {
        ApplicationEntity existing = getById(applicationId);
        if (!CANCELLABLE_STATUSES.contains(existing.getCurrentStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "ไม่สามารถยกเลิกคำขอที่กำลังพิจารณาขั้นสุดท้ายหรือสิ้นสุดแล้วได้"
            );
        }
        String cleanReason = cancelReason != null ? cancelReason.trim() : "";
        if (cleanReason.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "กรุณาระบุเหตุผลการยกเลิกคำขอ");
        }

        Instant now = Instant.now();
        String prevStatus = existing.getCurrentStatus();
        existing.setCurrentStatus("CANCELLED");
        existing.setCancelReason(cleanReason);
        existing.setCancelledAt(now);
        existing.setUpdatedAt(now);

        List<ApplicationStatusLog> logs = new ArrayList<>(existing.getStatusLogs());
        logs.add(new ApplicationStatusLog(
                sequences.nextSequence("log_id"),
                applicationId,
                prevStatus,
                "CANCELLED",
                existing.getApplicantId(),
                "ผู้ยื่นขอยกเลิกคำขอ: " + cleanReason,
                now
        ));
        existing.setStatusLogs(logs);

        return repository.save(existing);
    }

    private void validateType(String type) {
        if (type == null || !VALID_TYPES.contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ประเภทคำขอไม่ถูกต้อง");
        }
    }

    private void validateCompleteness(ApplicationSaveRequest req) {
        ApplicantInfo app = req.getApplicant();
        if (app == null || isBlank(app.getFullName()) || isBlank(app.getPhone()) || isBlank(app.getAddress())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "กรุณากรอกข้อมูลผู้ยื่นคำขอให้ครบถ้วน");
        }
        String digits = app.getCitizenId() != null ? app.getCitizenId().replaceAll("[-\\s]", "") : "";
        if (!digits.matches("\\d{13}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "กรุณากรอกเลขบัตรประชาชน/นิติบุคคล 13 หลัก");
        }

        PlantVarietyDetail detail = req.getPlantVarietyDetail();
        if (detail == null || isBlank(detail.getCropType()) || isBlank(detail.getVarietyNameTH())
                || isBlank(detail.getOriginHistory()) || isBlank(detail.getMorphologyTrait())
                || isBlank(detail.getPlantingLocation())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "กรุณากรอกข้อมูลรายละเอียดพันธุ์พืชให้ครบถ้วน");
        }

        List<ApplicationDocumentItem> docs = req.getDocuments();
        if (docs == null || docs.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "กรุณาแนบเอกสารประกอบคำขออย่างน้อย 1 ไฟล์");
        }
        for (ApplicationDocumentItem doc : docs) {
            if (isBlank(doc.getFileName()) || isBlank(doc.getFileUrl()) || isBlank(doc.getFileType())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ข้อมูลไฟล์เอกสารแนบไม่สมบูรณ์");
            }
        }
    }

    private boolean matchesQuery(ApplicationEntity app, String q) {
        if (contains(app.getApplicationNo(), q)) return true;
        if (app.getApplicant() != null && contains(app.getApplicant().getFullName(), q)) return true;
        if (app.getPlantVarietyDetail() != null) {
            PlantVarietyDetail d = app.getPlantVarietyDetail();
            return contains(d.getCropType(), q)
                    || contains(d.getVarietyNameTH(), q)
                    || contains(d.getVarietyNameEN(), q);
        }
        return false;
    }

    private int resolveApplicantId(ApplicationSaveRequest req) {
        if (req.getApplicantId() != null) return req.getApplicantId();
        if (req.getApplicant() != null && req.getApplicant().getApplicantId() != null) {
            return req.getApplicant().getApplicantId();
        }
        return 1001;
    }

    private ApplicantInfo normalizeApplicant(ApplicantInfo src, int applicantId) {
        if (src == null) return new ApplicantInfo(applicantId, "", "", "", "");
        return new ApplicantInfo(
                applicantId,
                safe(src.getFullName()),
                safe(src.getCitizenId()),
                safe(src.getPhone()),
                safe(src.getAddress())
        );
    }

    private PlantVarietyDetail normalizeDetail(PlantVarietyDetail src, int detailId, int appId) {
        if (src == null) return new PlantVarietyDetail(detailId, appId, "", "", "", "", "", "");
        return new PlantVarietyDetail(
                detailId,
                appId,
                safe(src.getCropType()),
                safe(src.getVarietyNameTH()),
                safe(src.getVarietyNameEN()),
                safe(src.getOriginHistory()),
                safe(src.getMorphologyTrait()),
                safe(src.getPlantingLocation())
        );
    }

    private List<ApplicationDocumentItem> normalizeDocuments(
            List<ApplicationDocumentItem> incoming,
            int appId,
            Map<Integer, ApplicationDocumentItem> oldDocById,
            Instant now
    ) {
        List<ApplicationDocumentItem> result = new ArrayList<>();
        if (incoming == null) return result;

        for (ApplicationDocumentItem item : incoming) {
            ApplicationDocumentItem prev = item.getDocumentId() != null ? oldDocById.get(item.getDocumentId()) : null;
            boolean unchangedFile = prev != null
                    && safe(prev.getFileUrl()).equals(safe(item.getFileUrl()))
                    && safe(prev.getFileName()).equals(safe(item.getFileName()));

            int docId = prev != null ? prev.getDocumentId() : sequences.nextSequence("document_id");
            String verifyStatus = unchangedFile && prev.getVerifyStatus() != null ? prev.getVerifyStatus() : "PENDING";
            String officerRemark = unchangedFile ? safe(prev.getOfficerRemark()) : "";
            Instant uploadedAt = item.getUploadedAt() != null ? item.getUploadedAt() : now;

            ApplicationDocumentItem normalized = new ApplicationDocumentItem(
                    docId,
                    appId,
                    safe(item.getFileName()),
                    safe(item.getFileUrl()),
                    safe(item.getFileType()).toUpperCase(Locale.ROOT),
                    verifyStatus,
                    officerRemark,
                    uploadedAt
            );
            normalized.setRejectionTypeId(unchangedFile ? prev.getRejectionTypeId() : null);
            result.add(normalized);
        }
        return result;
    }

    private String formatApplicationNo(int appId, Instant now) {
        int beYear = LocalDate.ofInstant(now, ZoneId.of("Asia/Bangkok")).getYear() + 543;
        return String.format("APP-%d-%04d", beYear, appId);
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static String safe(String s) {
        return s != null ? s.trim() : "";
    }

    private static boolean contains(String haystack, String q) {
        return haystack != null && haystack.toLowerCase(Locale.ROOT).contains(q);
    }
}
