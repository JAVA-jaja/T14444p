package th.ac.ipm.auth.platform;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/** Remembers in the database that demo data was removed (table "app_settings", id "demo-data"). */
@Component
public class DemoDataMark {
    static final String ID = "demo-data";

    @PersistenceContext
    private EntityManager em;

    public DemoDataMark() {
    }

    public boolean removed() {
        AppSetting setting = em.find(AppSetting.class, ID);
        return setting != null && setting.removed;
    }

    @Transactional
    public void markRemoved(String note) {
        AppSetting setting = em.find(AppSetting.class, ID);
        if (setting == null) {
            setting = new AppSetting();
            setting.id = ID;
        }
        setting.removed = true;
        setting.removedAt = OffsetDateTime.now().toString();
        setting.note = note;
        em.merge(setting);
    }
}
