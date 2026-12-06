package th.ac.ipm.auth.lawrepo.store;

import static org.springframework.data.mongodb.core.query.Criteria.where;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.lawrepo.db.SearchLogRecord;
import th.ac.ipm.auth.lawrepo.model.SearchLog;

/** Searches in table SearchLog. */
@Component
public class SearchLogTable {
    private final MongoTemplate mongo;

    public SearchLogTable(MongoTemplate mongo) { this.mongo = mongo; }

    public void save(SearchLog s) {
        SearchLogRecord r = new SearchLogRecord();
        r.id = LawTable.uuid(); r.keyword = s.keyword; r.searchType = s.searchType; r.resultCount = s.resultCount; r.searchedAt = s.at;
        r.userName = s.userName; r.conditions = s.conditions;
        mongo.insert(r);
    }

    /** The user's last 20 searches, newest first. */
    public List<SearchLog> findTop20ByUserNameOrderByAtDesc(String user) {
        return mongo.find(Query.query(where("userName").is(user)).with(Sort.by(Sort.Direction.DESC, "searchedAt")).limit(20), SearchLogRecord.class)
                .stream().map(r -> {
                    SearchLog s = new SearchLog();
                    s.userName = r.userName; s.keyword = r.keyword; s.searchType = r.searchType; s.at = r.searchedAt;
                    s.conditions = r.conditions; s.resultCount = r.resultCount;
                    return s;
                }).toList();
    }
}
