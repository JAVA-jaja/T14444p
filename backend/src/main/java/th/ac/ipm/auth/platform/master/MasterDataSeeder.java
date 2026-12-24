package th.ac.ipm.auth.platform.master;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.platform.PlantDirectory;

/** Adds the demo plants that table Plant does not have yet, fills ProtectionType when it is empty, and adds to table Country every ISO 3166-1 country it does not have yet (real reference data, see
 *  CountryReference) — before the two systems' demo data, which point to them. Runs after the indexes (MongoIndexes). */
@Component
@Order(10)
public class MasterDataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(MasterDataSeeder.class);
    private final MongoTemplate mongo;
    private final PlantDirectory directory;

    public MasterDataSeeder(MongoTemplate mongo, PlantDirectory directory) { this.mongo = mongo; this.directory = directory; }

    @Override
    public void run(ApplicationArguments args) {
        boolean added = false;
        // Plant: adds the demo plants that are missing (by Plant_Id); rows already there are not changed.
        java.util.Set<String> havePlants = new java.util.HashSet<>();
        mongo.findAll(PlantRecord.class).forEach(p -> havePlants.add(p.id));
        List<PlantRecord> missingPlants = MasterDemoData.plants().stream().filter(p -> !havePlants.contains(p.id)).toList();
        if (!missingPlants.isEmpty()) { mongo.insertAll(missingPlants); added = true; }
        if (mongo.count(new Query(), ProtectionTypeRecord.class) == 0) { mongo.insertAll(MasterDemoData.types()); added = true; }
        removeDemoVarieties();
        // Country: real reference data. Adds the countries that are missing (by CountryCode); rows already there are not changed.
        java.util.Set<String> have = new java.util.HashSet<>();
        mongo.findAll(CountryRecord.class).forEach(c -> have.add(c.countryCode));
        List<CountryRecord> missing = CountryReference.records().stream().filter(c -> !have.contains(c.countryCode)).toList();
        if (!missing.isEmpty()) { mongo.insertAll(missing); log.info("table Country: {} countries added (ISO 3166-1, real reference data)", missing.size()); }
        directory.reload();
        if (added) log.info("shared tables: plants and protection types added");
    }

    /** Varieties come from ระบบทะเบียนพันธุ์พืช, which keeps them in the same table. Databases made before the two were
     *  connected hold this backend's demo varieties there, without the registry's code and status; remove exactly those
     *  rows and their DEMO- records, so PlantDataSeeder (runs last) can fill the registry. Saved check results keep
     *  their own copy of the variety name and status, so the history still shows them. */
    private void removeDemoVarieties() {
        List<String> ids = MasterDemoData.varieties().stream().map(v -> v.id).toList();
        long varieties = mongo.remove(Query.query(Criteria.where("_id").in(ids).and("traits").is(MasterDemoData.DEMO_TRAITS)), PlantVarietyRecord.class).getDeletedCount();
        long records = mongo.remove(Query.query(Criteria.where("varietyId").in(ids).and("registrationNumber").regex("^DEMO-")), ProtectionRecordRow.class).getDeletedCount();
        if (varieties + records > 0) log.info("removed {} demo varieties and {} demo protection records: varieties now come from the plant registry", varieties, records);
    }
}
