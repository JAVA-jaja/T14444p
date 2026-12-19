package th.ac.ipm.notification.model;

import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "email_template_versions")
public class EmailTemplateVersionEntity {

    @Id
    private String id;
    private String templateId;
    private String type;
    private String subject;
    private String bodyHtml;
    private List<String> variables;
    private int version;
    private String updatedBy;
    private Instant updatedAt;

    public EmailTemplateVersionEntity() {}

    public EmailTemplateVersionEntity(EmailTemplateEntity source) {
        this.templateId = source.getId();
        this.type = source.getType();
        this.subject = source.getSubject();
        this.bodyHtml = source.getBodyHtml();
        this.variables = source.getVariables();
        this.version = source.getVersion();
        this.updatedBy = source.getUpdatedBy();
        this.updatedAt = source.getUpdatedAt();
    }

    public String getId() { return id; }
    public String getTemplateId() { return templateId; }
    public String getType() { return type; }
    public String getSubject() { return subject; }
    public String getBodyHtml() { return bodyHtml; }
    public List<String> getVariables() { return variables; }
    public int getVersion() { return version; }
    public String getUpdatedBy() { return updatedBy; }
    public Instant getUpdatedAt() { return updatedAt; }
}
