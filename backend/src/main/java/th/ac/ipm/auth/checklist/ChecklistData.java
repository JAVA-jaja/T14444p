package th.ac.ipm.auth.checklist;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Stored templates and the copies of their items used by individual checklists. */
public final class ChecklistData {
    private ChecklistData() { }

    @Document("checklist_templates")
    public static class Template {
        @Id public String id;
        public String rootId;
        public String name;
        public String certificateType;
        public int version;
        public boolean active;
        public String createdBy;
        public Instant createdAt;
        public List<TemplateItem> items = new ArrayList<>();
    }

    public static class TemplateItem {
        public String id;
        public String name;
        public String description;
        public boolean required;
        public boolean fileRequired;
        public List<String> acceptedTypes = new ArrayList<>();
        public int maxFileSizeMb;
        public int sortOrder;
        public String sampleFileId;
        public String sampleFileName;
    }

    @Document("user_checklists")
    public static class Checklist {
        @Id public String id;
        public String user;
        public String templateId;
        public String templateName;
        public int templateVersion;
        public String certificateType;
        public String applicationId;
        public String certificateId;
        public String status;
        public int progressPercent;
        public Instant createdAt;
        public Instant updatedAt;
        public List<ChecklistItem> items = new ArrayList<>();
    }

    public static class ChecklistItem extends TemplateItem {
        public boolean checked;
        public String fileId;
        public String originalFileName;
        public long fileSize;
        public Instant uploadedAt;
    }
}
