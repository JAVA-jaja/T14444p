package th.ac.ipm.auth.platform.master;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.platform.PlantDirectory;

/** Fills the shared tables Plant, PlantVariety, ProtectionType and ProtectionRecord with demo data (ข้อมูลสาธิต) when they
 *  are empty, and adds to table Country every ISO 3166-1 country it does not have yet (real reference data, see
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
        if (mongo.count(new Query(), PlantRecord.class) == 0) { mongo.insertAll(MasterDemoData.plants()); added = true; }
        if (mongo.count(new Query(), ProtectionTypeRecord.class) == 0) { mongo.insertAll(MasterDemoData.types()); added = true; }
        // Varieties belong to ระบบทะเบียนพันธุ์พืช, which is not in this branch. Demo varieties go in only when the table is empty.
        if (mongo.count(new Query(), PlantVarietyRecord.class) == 0) {
            mongo.insertAll(MasterDemoData.varieties());
            if (mongo.count(new Query(), ProtectionRecordRow.class) == 0) mongo.insertAll(MasterDemoData.records());
            added = true;
        }
        // Country: real reference data. Adds the countries that are missing (by CountryCode); rows already there are not changed.
        java.util.Set<String> have = new java.util.HashSet<>();
        mongo.findAll(CountryRecord.class).forEach(c -> have.add(c.countryCode));
        List<CountryRecord> missing = CountryReference.records().stream().filter(c -> !have.contains(c.countryCode)).toList();
        if (!missing.isEmpty()) { mongo.insertAll(missing); log.info("table Country: {} countries added (ISO 3166-1, real reference data)", missing.size()); }
        directory.reload();
        if (added) log.info("shared tables: demo plants, varieties and protection records (ข้อมูลสาธิต) added");
    }

}
