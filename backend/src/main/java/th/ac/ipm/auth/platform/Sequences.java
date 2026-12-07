package th.ac.ipm.auth.platform;

import java.util.function.IntSupplier;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

/** Running numbers for ids such as R11, PR-011, L8, T7 (collection "app_sequences").
 *  Each call is one atomic MongoDB update, so two people saving at the same time never get the same id. */
@Component
public class Sequences {
    private static final String COLLECTION = "app_sequences";
    private final MongoTemplate mongo;

    public Sequences(MongoTemplate mongo) { this.mongo = mongo; }

    /** Next number of {@code name}. The first time, the counter starts after {@code currentMax} (ids already stored). */
    public int next(String name, IntSupplier currentMax) {
        Query byName = Query.query(Criteria.where("_id").is(name));
        if (!mongo.exists(byName, COLLECTION)) {
            mongo.upsert(byName, new Update().max("value", currentMax.getAsInt()), COLLECTION);
        }
        Counter c = mongo.findAndModify(byName, new Update().inc("value", 1),
                FindAndModifyOptions.options().returnNew(true).upsert(true), Counter.class, COLLECTION);
        return c.value;
    }

    /** Digits of an id such as R12, PR-012 or REF-3 (0 when none). */
    public static int number(String id) {
        String digits = id == null ? "" : id.replaceAll("\\D", "");
        return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    }

    static class Counter { public String id; public int value; }
}
