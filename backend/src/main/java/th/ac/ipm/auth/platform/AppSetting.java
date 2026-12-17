package th.ac.ipm.auth.platform;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "app_settings")
public class AppSetting {
    @Id
    public String id;
    public boolean removed;
    public String removedAt;
    @Column(columnDefinition = "TEXT")
    public String note;
}
