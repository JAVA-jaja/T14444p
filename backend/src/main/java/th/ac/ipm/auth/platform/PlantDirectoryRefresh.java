package th.ac.ipm.auth.platform;

import java.util.Set;
import org.springframework.data.mongodb.core.mapping.event.AbstractMongoEventListener;
import org.springframework.data.mongodb.core.mapping.event.AfterDeleteEvent;
import org.springframework.data.mongodb.core.mapping.event.AfterSaveEvent;
import org.springframework.stereotype.Component;

/** Makes PlantDirectory read its tables again after a plant or variety is saved or deleted, so a variety added in
 *  ระบบทะเบียนพันธุ์พืช can be used in the other systems at once, without a restart. */
@Component
public class PlantDirectoryRefresh extends AbstractMongoEventListener<Object> {
    private static final Set<String> TABLES = Set.of("plants", "plant_varieties", "protection_records", "protection_types");
    private final PlantDirectory directory;

    public PlantDirectoryRefresh(PlantDirectory directory) { this.directory = directory; }

    @Override
    public void onAfterSave(AfterSaveEvent<Object> event) { if (TABLES.contains(event.getCollectionName())) directory.reload(); }
    @Override
    public void onAfterDelete(AfterDeleteEvent<Object> event) { if (TABLES.contains(event.getCollectionName())) directory.reload(); }
}
