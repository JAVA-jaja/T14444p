package th.ac.ipm.auth.platform;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import th.ac.ipm.auth.plantcheck.db.LawRecordEntity;
import th.ac.ipm.auth.plantcheck.db.LawVersionEntity;
import th.ac.ipm.auth.plantcheck.db.LegalReferenceRecord;
import th.ac.ipm.auth.plantcheck.db.RequiredDocumentRecord;
import th.ac.ipm.auth.plantcheck.db.Rule;
import th.ac.ipm.auth.plantcheck.db.RuleDocument;
import th.ac.ipm.auth.plantcheck.db.RuleScope;
import th.ac.ipm.auth.plantcheck.db.RuleVersion;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Puts the team's seed-data/*.json into an EMPTY PostgreSQL database. */
@Component
@Order(5)
public class SeedDataLoader implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(SeedDataLoader.class);
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    /** folder under seed-data/ → tables that must all be empty before that folder loads */
    static final Map<String, List<String>> GUARDS = new LinkedHashMap<>();
    static {
        GUARDS.put("plant-check", List.of("rules", "legal_references"));
        GUARDS.put("law-repository", List.of("laws", "topics"));
    }

    private static final Map<String, Class<?>> TABLE_ENTITIES = Map.of(
            "rules", Rule.class,
            "rule_versions", RuleVersion.class,
            "rule_scopes", RuleScope.class,
            "rule_documents", RuleDocument.class,
            "required_documents", RequiredDocumentRecord.class,
            "legal_references", LegalReferenceRecord.class,
            "laws", LawRecordEntity.class,
            "law_versions", LawVersionEntity.class
    );

    @PersistenceContext
    private EntityManager em;
    private final Environment env;

    public SeedDataLoader(Environment env) {
        this.env = env;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (!env.getProperty("SEED_DATA", Boolean.class, true)) {
            log.info("seed-data not loaded: SEED_DATA=false");
            return;
        }
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        for (Map.Entry<String, List<String>> system : GUARDS.entrySet()) {
            Resource[] files = resolver.getResources("classpath*:seed-data/" + system.getKey() + "/*.json");
            if (files.length == 0) continue;
            if (system.getValue().stream().anyMatch(this::tableHasRows)) continue;
            int added = 0;
            for (Resource file : files) {
                added += load(collectionOf(file), read(file));
            }
            log.info("{}: {} records added from seed-data (the team's real data)", system.getKey(), added);
        }
    }

    static String collectionOf(Resource file) {
        String name = file.getFilename();
        return name.substring(0, name.length() - ".json".length());
    }

    static JsonNode read(Resource file) throws IOException {
        try (var in = file.getInputStream()) {
            return MAPPER.readTree(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private boolean tableHasRows(String tableName) {
        Class<?> entity = TABLE_ENTITIES.get(tableName);
        if (entity == null) return false;
        return em.createQuery("SELECT COUNT(e) FROM " + entity.getSimpleName() + " e", Long.class)
                .getSingleResult() > 0;
    }

    private int load(String table, JsonNode records) {
        int added = 0;
        if ("app_sequences".equals(table)) {
            for (JsonNode node : records) {
                String name = node.get("_id").asText();
                int value = node.get("value").asInt();
                if (em.find(AppSequence.class, name) == null) {
                    em.persist(new AppSequence(name, value));
                    added++;
                }
            }
            return added;
        }
        Class<?> entityClass = TABLE_ENTITIES.get(table);
        if (entityClass == null) return 0;
        for (JsonNode node : records) {
            String id = node.get("_id").asText();
            if (em.find(entityClass, id) == null) {
                Object entity = MAPPER.convertValue(node, entityClass);
                if (entity instanceof Rule rule) {
                    rule.rev = null; // let JPA/Hibernate assign initial @Version cleanly on persist
                }
                em.persist(entity);
                added++;
            }
        }
        return added;
    }
}
