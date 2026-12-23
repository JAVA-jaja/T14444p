package th.ac.ipm.auth.plant.service;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import th.ac.ipm.auth.plant.dto.PlantVarietyPageResponse;
import th.ac.ipm.auth.plant.dto.PlantVarietyRequest;
import th.ac.ipm.auth.plant.exception.PlantException;
import th.ac.ipm.auth.plant.model.FieldChange;
import th.ac.ipm.auth.plant.model.PlantStatus;
import th.ac.ipm.auth.plant.model.PlantVariety;
import th.ac.ipm.auth.plant.model.PlantVarietyHistory;
import th.ac.ipm.auth.plant.repository.PlantVarietyHistoryRepository;
import th.ac.ipm.auth.plant.repository.PlantVarietyRepository;
import th.ac.ipm.auth.plant.security.PlantOfficerPrincipal;
import th.ac.ipm.auth.platform.PlantDirectory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

@Service
public class PlantVarietyService {

    private final PlantVarietyRepository plantRepository;
    private final PlantVarietyHistoryRepository historyRepository;
    private final PlantPhotoStorageService photoStorageService;
    private final PlantCodeGenerator codeGenerator;
    private final MongoTemplate mongoTemplate;
    private final PlantDirectory plantDirectory;

    public PlantVarietyService(
            PlantVarietyRepository plantRepository,
            PlantVarietyHistoryRepository historyRepository,
            PlantPhotoStorageService photoStorageService,
            PlantCodeGenerator codeGenerator,
            MongoTemplate mongoTemplate
    ) {
        this(plantRepository, historyRepository, photoStorageService, codeGenerator, mongoTemplate, null);
    }

    @Autowired
    public PlantVarietyService(
            PlantVarietyRepository plantRepository,
            PlantVarietyHistoryRepository historyRepository,
            PlantPhotoStorageService photoStorageService,
            PlantCodeGenerator codeGenerator,
            MongoTemplate mongoTemplate,
            ObjectProvider<PlantDirectory> plantDirectoryProvider
    ) {
        this.plantRepository = plantRepository;
        this.historyRepository = historyRepository;
        this.photoStorageService = photoStorageService;
        this.codeGenerator = codeGenerator;
        this.mongoTemplate = mongoTemplate;
        this.plantDirectory = plantDirectoryProvider != null ? plantDirectoryProvider.getIfAvailable() : null;
    }

    public PlantVarietyPageResponse search(String search, PlantStatus status, String plantType, int page, int size) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(100, Math.max(1, size));

        Query query = new Query();
        List<Criteria> criteria = new ArrayList<>();

        if (StringUtils.hasText(search)) {
            Pattern escaped = Pattern.compile(Pattern.quote(search.trim()), Pattern.CASE_INSENSITIVE);
            criteria.add(new Criteria().orOperator(
                    Criteria.where("name").regex(escaped),
                    Criteria.where("code").regex(escaped)
            ));
        }

        if (status != null) {
            criteria.add(Criteria.where("status").is(status));
        }

        if (StringUtils.hasText(plantType)) {
            criteria.add(Criteria.where("plantType").is(plantType.trim()));
        }

        if (!criteria.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(criteria.toArray(new Criteria[0])));
        }

        long total = mongoTemplate.count(query, PlantVariety.class);
        query.with(PageRequest.of(
                safePage - 1,
                safeSize,
                Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.asc("code"))
        ));
        List<PlantVariety> items = mongoTemplate.find(query, PlantVariety.class);

        return new PlantVarietyPageResponse(items, safePage, safeSize, total);
    }

    public PlantVariety findById(String id) {
        return plantRepository.findById(id)
                .orElseThrow(() -> new PlantException(HttpStatus.NOT_FOUND, "ไม่พบข้อมูลพันธุ์พืช"));
    }

    public PlantVariety create(PlantVarietyRequest req, MultipartFile[] photos, PlantOfficerPrincipal officer) {
        String code = codeGenerator.nextCode();
        if (plantRepository.existsByCode(code)) {
            throw new PlantException(HttpStatus.CONFLICT, "รหัสพันธุ์พืชนี้มีอยู่แล้ว");
        }

        List<String> storedPhotos = photoStorageService.storeAll(photos);
        Instant now = Instant.now();

        PlantVariety plant = new PlantVariety();
        plant.setCode(code);
        plant.setName(req.getName().trim());
        plant.setPlantType(req.getPlantType().trim());
        plant.setTraits(req.getTraits().trim());
        plant.setOrigin(trimOrNull(req.getOrigin()));
        plant.setHarvestPeriod(trimOrNull(req.getHarvestPeriod()));
        plant.setDiseaseResistance(trimOrNull(req.getDiseaseResistance()));
        plant.setLegalRestrictions(trimOrNull(req.getLegalRestrictions()));
        plant.setStatus(req.getStatus());
        plant.setPlantId(trimOrNull(req.getPlantId()));
        plant.setPhotoUrls(storedPhotos);
        plant.setCreatedAt(now);
        plant.setUpdatedAt(now);

        PlantVariety saved = plantRepository.save(plant);

        Map<String, FieldChange> initial = new LinkedHashMap<>();
        initial.put("code", new FieldChange(null, saved.getCode()));
        initial.put("name", new FieldChange(null, saved.getName()));
        initial.put("plantType", new FieldChange(null, saved.getPlantType()));
        initial.put("status", new FieldChange(null, saved.getStatus().name()));
        if (!storedPhotos.isEmpty()) {
            initial.put("photoUrls", new FieldChange(List.of(), storedPhotos));
        }

        PlantVarietyHistory history = new PlantVarietyHistory();
        history.setVarietyId(saved.getId());
        history.setOfficerId(officer.userId());
        history.setOfficerName(officer.name());
        history.setAction("CREATE");
        history.setChangedData(initial);
        history.setUpdatedAt(now);
        historyRepository.save(history);

        if (plantDirectory != null) {
            plantDirectory.reload();
        }
        return saved;
    }

    public PlantVariety update(String id, PlantVarietyRequest req, MultipartFile[] photos, PlantOfficerPrincipal officer) {
        PlantVariety existing = findById(id);

        if (req.getVersion() != null && !Objects.equals(existing.getVersion(), req.getVersion())) {
            throw new PlantException(HttpStatus.CONFLICT, "ข้อมูลถูกแก้ไขโดยผู้อื่น กรุณาโหลดใหม่");
        }

        List<String> oldPhotos = existing.getPhotoUrls() != null ? new ArrayList<>(existing.getPhotoUrls()) : new ArrayList<>();
        List<String> nextPhotos = new ArrayList<>(oldPhotos);
        if (req.getRemovePhotoUrls() != null && !req.getRemovePhotoUrls().isEmpty()) {
            nextPhotos.removeAll(req.getRemovePhotoUrls());
        }
        List<String> addedPhotos = photoStorageService.storeAll(photos);
        nextPhotos.addAll(addedPhotos);

        Map<String, FieldChange> changes = new LinkedHashMap<>();
        recordDiff(changes, "name", existing.getName(), req.getName().trim());
        recordDiff(changes, "plantType", existing.getPlantType(), req.getPlantType().trim());
        recordDiff(changes, "traits", existing.getTraits(), req.getTraits().trim());
        recordDiff(changes, "origin", existing.getOrigin(), trimOrNull(req.getOrigin()));
        recordDiff(changes, "harvestPeriod", existing.getHarvestPeriod(), trimOrNull(req.getHarvestPeriod()));
        recordDiff(changes, "diseaseResistance", existing.getDiseaseResistance(), trimOrNull(req.getDiseaseResistance()));
        recordDiff(changes, "legalRestrictions", existing.getLegalRestrictions(), trimOrNull(req.getLegalRestrictions()));
        recordDiff(changes, "plantId", existing.getPlantId(), trimOrNull(req.getPlantId()));

        boolean statusChanged = existing.getStatus() != req.getStatus();
        if (statusChanged) {
            changes.put("status", new FieldChange(
                    existing.getStatus() != null ? existing.getStatus().name() : null,
                    req.getStatus() != null ? req.getStatus().name() : null
            ));
        }

        if (!Objects.equals(oldPhotos, nextPhotos)) {
            changes.put("photoUrls", new FieldChange(oldPhotos, nextPhotos));
        }

        // Spec 5.1: ถ้าไม่มีค่าใดเปลี่ยน ไม่สร้างประวัติ
        if (changes.isEmpty()) {
            return existing;
        }

        Instant now = Instant.now();
        existing.setName(req.getName().trim());
        existing.setPlantType(req.getPlantType().trim());
        existing.setTraits(req.getTraits().trim());
        existing.setOrigin(trimOrNull(req.getOrigin()));
        existing.setHarvestPeriod(trimOrNull(req.getHarvestPeriod()));
        existing.setDiseaseResistance(trimOrNull(req.getDiseaseResistance()));
        existing.setLegalRestrictions(trimOrNull(req.getLegalRestrictions()));
        existing.setStatus(req.getStatus());
        existing.setPlantId(trimOrNull(req.getPlantId()));
        existing.setPhotoUrls(nextPhotos);
        existing.setUpdatedAt(now);

        PlantVariety saved = plantRepository.save(existing);

        PlantVarietyHistory history = new PlantVarietyHistory();
        history.setVarietyId(saved.getId());
        history.setOfficerId(officer.userId());
        history.setOfficerName(officer.name());
        history.setAction(statusChanged ? "STATUS_CHANGE" : "UPDATE");
        history.setChangedData(changes);
        history.setUpdatedAt(now);
        historyRepository.save(history);

        if (plantDirectory != null) {
            plantDirectory.reload();
        }
        return saved;
    }

    public List<PlantVarietyHistory> getHistories(String id) {
        findById(id);
        return historyRepository.findByVarietyIdOrderByUpdatedAtDesc(id);
    }

    private void recordDiff(Map<String, FieldChange> changes, String field, String oldVal, String newVal) {
        String a = oldVal != null ? oldVal.trim() : null;
        String b = newVal != null ? newVal.trim() : null;
        if (a != null && a.isEmpty()) a = null;
        if (b != null && b.isEmpty()) b = null;
        if (!Objects.equals(a, b)) {
            changes.put(field, new FieldChange(a, b));
        }
    }

    private String trimOrNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
