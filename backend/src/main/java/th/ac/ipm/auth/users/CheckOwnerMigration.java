package th.ac.ipm.auth.users;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.platform.master.UserAccount;

/** Saved checks used to be stored under the user's name; stores the account id instead, so renaming an account keeps its
 *  history and a person with the same name cannot see it. A name that matches no or several accounts is left as it is. */
@Component
@Order(40) // after UserAccountSeeder
public class CheckOwnerMigration implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(CheckOwnerMigration.class);
    private final MongoTemplate mongo;
    public CheckOwnerMigration(MongoTemplate mongo) { this.mongo = mongo; }

    @Override
    public void run(ApplicationArguments args) {
        for (String owner : mongo.findDistinct(new Query(), "userId", "check_records", String.class)) {
            if (mongo.findById(owner, UserAccount.class) != null) continue;
            List<UserAccount> named = mongo.find(Query.query(Criteria.where("name").is(owner)), UserAccount.class);
            if (named.size() != 1) { log.warn("check_records: owner is not a known account, left unchanged"); continue; }
            long n = mongo.updateMulti(Query.query(Criteria.where("userId").is(owner)), Update.update("userId", named.get(0).id), "check_records").getModifiedCount();
            log.info("check_records: {} saved checks now belong to account {}", n, named.get(0).id);
        }
    }
}
