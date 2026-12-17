package th.ac.ipm.auth.platform.master;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import th.ac.ipm.auth.platform.PlantDirectory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Fills the shared tables Plant, PlantVarietyRecord, ProtectionType, ProtectionRecordRow and ISO 3166-1 Countries. */
@Component
@Order(10)
public class MasterDataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(MasterDataSeeder.class);

    @PersistenceContext
    private EntityManager em;
    private final PlantDirectory directory;

    public MasterDataSeeder(PlantDirectory directory) {
        this.directory = directory;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        boolean added = false;
        if (count("PlantRecord") == 0) { persistAll(MasterDemoData.plants()); added = true; }
        if (count("PlantVarietyRecord") == 0) { persistAll(MasterDemoData.varieties()); added = true; }
        if (count("ProtectionTypeRecord") == 0) { persistAll(MasterDemoData.types()); added = true; }
        if (count("ProtectionRecordRow") == 0) { persistAll(MasterDemoData.records()); added = true; }

        Set<String> have = new HashSet<>(em.createQuery("SELECT c.countryCode FROM CountryRecord c", String.class).getResultList());
        List<CountryRecord> missing = CountryReference.records().stream().filter(c -> !have.contains(c.countryCode)).toList();
        if (!missing.isEmpty()) {
            persistAll(missing);
            log.info("table Country: {} countries added (ISO 3166-1, real reference data)", missing.size());
        }
        directory.reload();
        if (added) log.info("shared tables: demo plants, varieties and protection records (ข้อมูลสาธิต) added");
    }

    private long count(String entityName) {
        return em.createQuery("SELECT COUNT(x) FROM " + entityName + " x", Long.class).getSingleResult();
    }

    private void persistAll(List<?> rows) {
        for (Object row : rows) {
            em.persist(row);
        }
    }
}
