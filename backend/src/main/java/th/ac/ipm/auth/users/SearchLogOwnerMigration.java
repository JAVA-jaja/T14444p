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

/** Law searches used to be stored under the user's name; stores the account id instead, so two people with the same name do
 *  not see each other's searches. A name that matches no or several accounts is left as it is (nobody sees those rows). */
@Component
@Order(40) // after UserAccountSeeder
public class SearchLogOwnerMigration implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(SearchLogOwnerMigration.class);
    private static final String LOGS = "search_logs";
    private final MongoTemplate mongo;
    public SearchLogOwnerMigration(MongoTemplate mongo) { this.mongo = mongo; }

    @Override
    public void run(ApplicationArguments args) {
        Criteria old = Criteria.where("userId").is(null).and("userName").ne(null);
        for (String name : mongo.findDistinct(Query.query(old), "userName", LOGS, String.class)) {
            List<UserAccount> named = mongo.find(Query.query(Criteria.where("name").is(name)), UserAccount.class);
            if (named.size() != 1) { log.warn("search_logs: owner is not exactly one known account, left unchanged"); continue; }
            long n = mongo.updateMulti(Query.query(Criteria.where("userId").is(null).and("userName").is(name)),
                    new Update().set("userId", named.get(0).id).unset("userName"), LOGS).getModifiedCount();
            log.info("search_logs: {} searches now belong to account {}", n, named.get(0).id);
        }
    }
}
