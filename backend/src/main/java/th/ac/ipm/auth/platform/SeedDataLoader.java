package th.ac.ipm.auth.platform;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.mongodb.client.MongoCollection;
import org.bson.BsonArray;
import org.bson.BsonDocument;
import org.bson.BsonValue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

/** Puts the team's real data (src/main/resources/seed-data/&lt;system&gt;/&lt;collection&gt;.json, exported from the team's
 *  working database) into an EMPTY database, so a fresh setup shows the same requirements, laws and summaries.
 *  Runs before the demo seeders (MasterDataSeeder 10, law repository 20, plant check 30): they then find data and add nothing.
 *  A system's files load only when all its GUARDS tables are empty; data already in the database is never changed.
 *  Turn off with the environment variable SEED_DATA=false (an empty database then gets the demo data, as before). */
@Component
@Order(5)
public class SeedDataLoader implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(SeedDataLoader.class);
    /** folder under seed-data/ → tables that must all be empty before that folder loads */
    static final Map<String, List<String>> GUARDS = new LinkedHashMap<>();
    static {
        GUARDS.put("plant-check", List.of("rules", "legal_references"));
        GUARDS.put("law-repository", List.of("laws", "topics"));
    }

    private final MongoTemplate mongo;
    private final Environment env;

    public SeedDataLoader(MongoTemplate mongo, Environment env) { this.mongo = mongo; this.env = env; }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        if (!env.getProperty("SEED_DATA", Boolean.class, true)) { log.info("seed-data not loaded: SEED_DATA=false"); return; }
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        for (Map.Entry<String, List<String>> system : GUARDS.entrySet()) {
            Resource[] files = resolver.getResources("classpath*:seed-data/" + system.getKey() + "/*.json");
            if (files.length == 0) continue;
            if (system.getValue().stream().anyMatch(t -> mongo.getCollection(t).countDocuments() > 0)) continue;
            int added = 0;
            for (Resource file : files) added += load(collectionOf(file), read(file));
            log.info("{}: {} records added from seed-data (the team's real data)", system.getKey(), added);
        }
    }

    static String collectionOf(Resource file) {
        String name = file.getFilename();
        return name.substring(0, name.length() - ".json".length());
    }

    static BsonArray read(Resource file) throws IOException {
        try (var in = file.getInputStream()) { return BsonArray.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)); }
    }

    /** Inserts each record whose _id is not in the table yet (app_sequences is shared by both systems). */
    private int load(String collection, BsonArray records) {
        MongoCollection<BsonDocument> table = mongo.getDb().getCollection(collection, BsonDocument.class);
        int added = 0;
        for (BsonValue v : records) {
            BsonDocument doc = v.asDocument();
            if (table.countDocuments(new BsonDocument("_id", doc.get("_id"))) == 0) { table.insertOne(doc); added++; }
        }
        return added;
    }
}
