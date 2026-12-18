package th.ac.ipm.auth.checklist;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.checklist.ChecklistData.Checklist;
import th.ac.ipm.auth.checklist.ChecklistData.ChecklistItem;
import th.ac.ipm.auth.checklist.ChecklistData.Template;
import th.ac.ipm.auth.checklist.ChecklistData.TemplateItem;
import static org.springframework.data.mongodb.core.query.Criteria.where;

/** Template versions, individual document lists and their progress. */
@Service
public class ChecklistService {
    private static final Set<String> FILE_TYPES = Set.of("pdf", "jpg", "jpeg", "png", "doc", "docx", "xls", "xlsx");
    private final MongoTemplate mongo;
    private final ChecklistFiles files;

    public ChecklistService(MongoTemplate mongo, ChecklistFiles files) {
        this.mongo = mongo;
        this.files = files;
    }

    public List<Template> templates(boolean all) {
        Query query = all ? new Query() : Query.query(where("active").is(true));
        return mongo.find(query.with(Sort.by(Sort.Direction.DESC, "createdAt")), Template.class);
    }

    public Template createTemplate(TemplateInput input, String actor) {
        if (input == null || blank(input.name()) || blank(input.certificateType()) || input.items() == null
                || input.items().isEmpty() || input.items().size() > 100) {
            throw bad("กรุณาระบุชื่อแม่แบบ ประเภทใบรับรอง และรายการเอกสาร");
        }
        Template source = blank(input.sourceId()) ? null : template(input.sourceId());
        Template result = new Template();
        result.id = id();
        result.rootId = source == null ? result.id : source.rootId;
        result.version = source == null ? 1 : mongo.find(Query.query(where("rootId").is(result.rootId)), Template.class)
                .stream().mapToInt(t -> t.version).max().orElse(0) + 1;
        result.name = text(input.name(), 160);
        result.certificateType = text(input.certificateType(), 100);
        result.createdBy = actor;
        result.createdAt = Instant.now();
        result.active = false;
        Set<String> names = new HashSet<>();
        for (ItemInput item : input.items()) {
            if (item == null || blank(item.name()) || !names.add(item.name().trim().toLowerCase(Locale.ROOT))) {
                throw bad("ชื่อรายการเอกสารต้องไม่ว่างและไม่ซ้ำกัน");
            }
            List<String> types = item.acceptedTypes() == null ? List.of() : item.acceptedTypes().stream()
                    .map(t -> t == null ? "" : t.trim().toLowerCase(Locale.ROOT)).distinct().toList();
            if ((item.fileRequired() && types.isEmpty()) || !FILE_TYPES.containsAll(types)
                    || item.maxFileSizeMb() < 1 || item.maxFileSizeMb() > 20) {
                throw bad("กรุณาระบุชนิดไฟล์และขนาดไม่เกิน 20 MB");
            }
            TemplateItem row = new TemplateItem();
            TemplateItem previous = source == null || blank(item.id()) ? null : source.items.stream()
                    .filter(i -> i.id.equals(item.id())).findFirst().orElse(null);
            row.id = previous == null ? id() : previous.id;
            row.name = text(item.name(), 160);
            row.description = text(item.description(), 1000);
            row.required = item.required();
            row.fileRequired = item.fileRequired();
            row.acceptedTypes = new ArrayList<>(types);
            row.maxFileSizeMb = item.maxFileSizeMb();
            row.sortOrder = result.items.size();
            if (previous != null) {
                row.sampleFileId = previous.sampleFileId;
                row.sampleFileName = previous.sampleFileName;
            }
            result.items.add(row);
        }
        mongo.insert(result);
        setActive(result.id, true);
        result.active = true;
        return result;
    }

    public Template setActive(String id, boolean active) {
        Template result = template(id);
        if (active) {
            mongo.updateMulti(Query.query(where("rootId").is(result.rootId)), Update.update("active", false), Template.class);
        }
        result.active = active;
        return mongo.save(result);
    }

    public Template sample(String templateId, String itemId, MultipartFile file) {
        Template result = template(templateId);
        TemplateItem item = result.items.stream().filter(i -> i.id.equals(itemId)).findFirst()
                .orElseThrow(() -> missing("ไม่พบรายการในแม่แบบ"));
        if (item.acceptedTypes.isEmpty()) throw bad("กรุณากำหนดชนิดไฟล์ในรายการก่อนแนบตัวอย่าง");
        item.sampleFileId = files.store(file, item.acceptedTypes, item.maxFileSizeMb);
        item.sampleFileName = file.getOriginalFilename();
        return mongo.save(result);
    }

    public String templateSample(String templateId, String itemId, boolean admin) {
        Template result = template(templateId);
        if (!result.active && !admin) throw missing("ไม่พบแม่แบบที่ใช้งาน");
        return result.items.stream().filter(i -> i.id.equals(itemId)).map(i -> i.sampleFileId)
                .filter(s -> s != null && !s.isBlank()).findFirst().orElseThrow(() -> missing("ไม่พบไฟล์ตัวอย่าง"));
    }

    public List<Checklist> mine(String user) {
        return mongo.find(Query.query(where("user").is(user)).with(Sort.by(Sort.Direction.DESC, "updatedAt")), Checklist.class);
    }

    public Checklist create(String user, ChecklistInput input) {
        if (input == null || blank(input.templateId())) throw bad("กรุณาเลือกแม่แบบ");
        Template template = template(input.templateId());
        if (!template.active) throw bad("แม่แบบนี้ไม่ได้เปิดใช้งาน");
        Checklist result = new Checklist();
        result.id = id();
        result.user = user;
        result.templateId = template.id;
        result.templateName = template.name;
        result.templateVersion = template.version;
        result.certificateType = template.certificateType;
        result.applicationId = text(input.applicationId(), 100);
        result.certificateId = text(input.certificateId(), 100);
        result.createdAt = Instant.now();
        for (TemplateItem item : template.items) {
            ChecklistItem copy = new ChecklistItem();
            copy.id = item.id;
            copy.name = item.name;
            copy.description = item.description;
            copy.required = item.required;
            copy.fileRequired = item.fileRequired;
            copy.acceptedTypes = new ArrayList<>(item.acceptedTypes);
            copy.maxFileSizeMb = item.maxFileSizeMb;
            copy.sortOrder = item.sortOrder;
            copy.sampleFileId = item.sampleFileId;
            copy.sampleFileName = item.sampleFileName;
            result.items.add(copy);
        }
        calculate(result);
        return mongo.insert(result);
    }

    public Checklist get(String user, String id) {
        Checklist result = mongo.findOne(Query.query(where("_id").is(id).and("user").is(user)), Checklist.class);
        if (result == null) throw missing("ไม่พบเช็กลิสต์");
        return result;
    }

    public Checklist check(String user, String id, String itemId, boolean checked) {
        Checklist result = get(user, id);
        ChecklistItem item = item(result, itemId);
        if (checked && item.fileRequired && blank(item.fileId)) throw bad("กรุณาแนบไฟล์ก่อนติ๊กรายการนี้");
        item.checked = checked;
        return save(result);
    }

    public Checklist upload(String user, String id, String itemId, MultipartFile file) {
        Checklist result = get(user, id);
        ChecklistItem item = item(result, itemId);
        String previous = item.fileId;
        String stored = files.store(file, item.acceptedTypes, item.maxFileSizeMb);
        item.fileId = stored;
        item.originalFileName = file.getOriginalFilename();
        item.fileSize = file.getSize();
        item.uploadedAt = Instant.now();
        item.checked = true;
        try {
            save(result);
        } catch (RuntimeException e) {
            files.delete(stored);
            throw e;
        }
        files.delete(previous);
        return result;
    }

    public Checklist removeFile(String user, String id, String itemId) {
        Checklist result = get(user, id);
        ChecklistItem item = item(result, itemId);
        String previous = item.fileId;
        item.fileId = null;
        item.originalFileName = null;
        item.fileSize = 0;
        item.uploadedAt = null;
        if (item.fileRequired) item.checked = false;
        save(result);
        files.delete(previous);
        return result;
    }

    public ChecklistItem item(Checklist checklist, String itemId) {
        return checklist.items.stream().filter(i -> i.id.equals(itemId)).findFirst()
                .orElseThrow(() -> missing("ไม่พบรายการเอกสาร"));
    }

    private Template template(String id) {
        Template result = mongo.findById(id, Template.class);
        if (result == null) throw missing("ไม่พบแม่แบบ");
        return result;
    }

    private Checklist save(Checklist result) {
        calculate(result);
        return mongo.save(result);
    }

    private static void calculate(Checklist result) {
        long checked = result.items.stream().filter(i -> i.checked).count();
        result.progressPercent = result.items.isEmpty() ? 0 : (int) Math.round(100.0 * checked / result.items.size());
        result.status = result.items.stream().filter(i -> i.required).allMatch(i -> i.checked) ? "ready" : "in-progress";
        result.updatedAt = Instant.now();
        if (result.createdAt == null) result.createdAt = result.updatedAt;
    }

    private static String id() { return UUID.randomUUID().toString(); }
    private static boolean blank(String s) { return s == null || s.isBlank(); }
    private static String text(String s, int max) {
        String value = s == null ? "" : s.trim();
        if (value.length() > max) throw bad("ข้อความยาวเกินกำหนด");
        return value;
    }
    private static ResponseStatusException bad(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static ResponseStatusException missing(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }

    public record TemplateInput(String sourceId, String name, String certificateType, List<ItemInput> items) { }
    public record ItemInput(String id, String name, String description, boolean required, boolean fileRequired,
                            List<String> acceptedTypes, int maxFileSizeMb) { }
    public record ChecklistInput(String templateId, String applicationId, String certificateId) { }
}
