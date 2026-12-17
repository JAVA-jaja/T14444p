package th.ac.ipm.auth.platform;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bson.BsonArray;
import org.bson.BsonValue;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/** The real-data files that SeedDataLoader puts into an empty database: each one reads, every record has its own _id,
 *  and every folder is one SeedDataLoader knows (with its guard tables among the files). */
class SeedDataFilesTest {
    private final PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

    @Test void everyFileReadsWithUniqueIds() throws Exception {
        Resource[] files = resolver.getResources("classpath*:seed-data/*/*.json");
        assertTrue(files.length > 0, "seed-data files found");
        for (Resource f : files) {
            BsonArray records = SeedDataLoader.read(f);
            assertFalse(records.isEmpty(), "records in " + f.getFilename());
            Set<BsonValue> ids = new HashSet<>();
            for (BsonValue r : records) assertTrue(ids.add(r.asDocument().get("_id")), "_id once in " + f.getFilename());
        }
    }

    @Test void foldersAreKnownAndHaveTheirGuardTables() throws Exception {
        for (Resource f : resolver.getResources("classpath*:seed-data/*/*.json")) {
            String folder = f.getURL().toString().replaceAll(".*/seed-data/([^/]+)/[^/]+$", "$1");
            assertTrue(SeedDataLoader.GUARDS.containsKey(folder), "folder known to SeedDataLoader: " + folder);
        }
        for (var e : SeedDataLoader.GUARDS.entrySet()) {
            Resource[] files = resolver.getResources("classpath*:seed-data/" + e.getKey() + "/*.json");
            if (files.length == 0) continue; // that system is not on this branch
            List<String> tables = java.util.Arrays.stream(files).map(SeedDataLoader::collectionOf).toList();
            for (String guard : e.getValue()) assertTrue(tables.contains(guard), e.getKey() + " has " + guard + ".json");
        }
    }
}
