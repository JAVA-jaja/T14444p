package th.ac.ipm.auth.platform;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexResolver;
import org.springframework.data.mongodb.core.index.MongoPersistentEntityIndexResolver;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;
import org.springframework.stereotype.Component;

/** Creates the indexes declared with @Indexed / @CompoundIndex on the table classes (db packages) at start-up, before the demo
 *  data is added. Spring Boot does not create them by itself (auto-index-creation is off by default). */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class MongoIndexes implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(MongoIndexes.class);
    private static final String[] TABLES = {
        "th.ac.ipm.auth.plantcheck.db.Rule", "th.ac.ipm.auth.plantcheck.db.RuleVersion", "th.ac.ipm.auth.plantcheck.db.RuleScope",
        "th.ac.ipm.auth.plantcheck.db.RuleDocument", "th.ac.ipm.auth.plantcheck.db.RequiredDocumentRecord",
        "th.ac.ipm.auth.plantcheck.db.LegalReferenceRecord", "th.ac.ipm.auth.plantcheck.db.CheckRecord",
        "th.ac.ipm.auth.plantcheck.db.CheckResult", "th.ac.ipm.auth.plantcheck.db.RequirementResult",
        "th.ac.ipm.auth.lawrepo.db.LawRecord", "th.ac.ipm.auth.lawrepo.db.LawVersionRecord", "th.ac.ipm.auth.lawrepo.db.RevisionHistory",
        "th.ac.ipm.auth.lawrepo.db.LawSummaryRecord", "th.ac.ipm.auth.lawrepo.db.VerificationHistory", "th.ac.ipm.auth.lawrepo.db.TopicRecord",
        "th.ac.ipm.auth.lawrepo.db.LawTopic", "th.ac.ipm.auth.lawrepo.db.LawPlant", "th.ac.ipm.auth.lawrepo.db.SearchLogRecord",
        "th.ac.ipm.auth.platform.master.PlantVarietyRecord", "th.ac.ipm.auth.platform.master.CountryRecord", "th.ac.ipm.auth.platform.master.ProtectionRecordRow",
        "th.ac.ipm.auth.platform.master.UserAccount", "th.ac.ipm.auth.platform.master.SupportRequest"};

    private final MongoTemplate mongo;
    private final MongoMappingContext mapping;

    public MongoIndexes(MongoTemplate mongo, MongoMappingContext mapping) { this.mongo = mongo; this.mapping = mapping; }

    @Override
    public void run(ApplicationArguments args) {
        IndexResolver resolver = new MongoPersistentEntityIndexResolver(mapping);
        int n = 0;
        for (String name : TABLES) {
            Class<?> cls;
            try {
                cls = Class.forName(name);
            } catch (ClassNotFoundException notInThisBuild) {
                continue; // a subsystem that is not in this build (e.g. ระบบคลังกฎหมายและมาตรฐาน before it is merged)
            }
            if (!cls.isAnnotationPresent(Document.class)) continue;
            for (var index : resolver.resolveIndexFor(cls)) { mongo.indexOps(cls).ensureIndex(index); n++; }
        }
        log.info("database: {} indexes checked", n);
    }
}
