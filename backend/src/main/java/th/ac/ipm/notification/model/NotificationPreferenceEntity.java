package th.ac.ipm.notification.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "notification_preferences")
@CompoundIndex(name = "idx_user_type", def = "{'userId': 1, 'type': 1}", unique = true)
public class NotificationPreferenceEntity {
    @Id
    private String id;
    private String userId;
    private String type;
    private boolean webEnabled = true;
    private boolean emailEnabled = true;

    public NotificationPreferenceEntity() {}

    public NotificationPreferenceEntity(String userId, String type, boolean webEnabled, boolean emailEnabled) {
        this.userId = userId;
        this.type = type;
        this.webEnabled = webEnabled;
        this.emailEnabled = emailEnabled;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public boolean isWebEnabled() { return webEnabled; }
    public void setWebEnabled(boolean webEnabled) { this.webEnabled = webEnabled; }
    public boolean isEmailEnabled() { return emailEnabled; }
    public void setEmailEnabled(boolean emailEnabled) { this.emailEnabled = emailEnabled; }
}
