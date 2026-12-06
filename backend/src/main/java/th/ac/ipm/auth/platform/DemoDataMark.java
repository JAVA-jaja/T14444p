package th.ac.ipm.auth.platform;

import java.time.OffsetDateTime;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

/** Remembers in the database that the demo data (ข้อมูลสาธิต) of คลังกฎหมาย and ระบบตรวจสอบข้อกำหนดฯ was removed,
 *  so their demo seeders do not put it back when the tables are empty (collection "app_settings", document "demo-data").
 *  Not a table of the combined database diagram: a setting of this backend, like app_sequences.
 *  To get the demo data back in an empty database: delete that document (or use a new database). */
@Component
public class DemoDataMark {
    static final String COLLECTION = "app_settings";
    static final String ID = "demo-data";
    private final MongoTemplate mongo;

    public DemoDataMark(MongoTemplate mongo) { this.mongo = mongo; }

    private static Query doc() { return Query.query(Criteria.where("_id").is(ID).and("removed").is(true)); }

    public boolean removed() { return mongo.exists(doc(), COLLECTION); }

    public void markRemoved(String note) {
        mongo.upsert(Query.query(Criteria.where("_id").is(ID)),
                new Update().set("removed", true).set("removedAt", OffsetDateTime.now().toString()).set("note", note), COLLECTION);
    }
}
