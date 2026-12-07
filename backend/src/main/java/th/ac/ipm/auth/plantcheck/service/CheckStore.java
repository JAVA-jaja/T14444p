package th.ac.ipm.auth.plantcheck.service;

import static org.springframework.data.mongodb.core.query.Criteria.where;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.plantcheck.db.CheckRecord;
import th.ac.ipm.auth.plantcheck.db.CheckResult;
import th.ac.ipm.auth.plantcheck.db.RequirementResult;

/** Saved checks in the tables of the database diagram: CheckRecord (what the farmer chose) 1–1 CheckResult (overall result)
 *  1–1..* RequirementResult (one per rule version that matched). */
@Component
public class CheckStore {
    /** One saved check as stored. */
    public record Stored(CheckRecord record, CheckResult result, List<RequirementResult> items) { }

    private final MongoTemplate mongo;

    public CheckStore(MongoTemplate mongo) { this.mongo = mongo; }

    /** Writes the result first, then the record that points to it (a record is never left without its result). */
    public Stored save(Stored s) {
        s.result().id = RuleStore.uuid();
        mongo.insert(s.result());
        for (int i = 0; i < s.items().size(); i++) {
            RequirementResult it = s.items().get(i);
            it.id = RuleStore.uuid(); it.resultId = s.result().id; it.sortOrder = i;
        }
        if (!s.items().isEmpty()) mongo.insertAll(s.items());
        s.record().id = RuleStore.uuid();
        s.record().resultId = s.result().id;
        mongo.insert(s.record());
        return s;
    }

    /** The user's checks, newest first. */
    public List<Stored> findByUser(String userId) {
        List<CheckRecord> records = mongo.find(Query.query(where("userId").is(userId)).with(Sort.by(Sort.Direction.DESC, "savedAt")), CheckRecord.class);
        return withResults(records);
    }

    public Optional<Stored> find(String id, String userId) {
        CheckRecord r = mongo.findOne(Query.query(where("_id").is(id).and("userId").is(userId)), CheckRecord.class);
        return r == null ? Optional.empty() : Optional.of(withResults(List.of(r)).get(0));
    }

    private List<Stored> withResults(List<CheckRecord> records) {
        List<String> ids = records.stream().map(r -> r.resultId).toList();
        Map<String, CheckResult> results = mongo.find(Query.query(where("_id").in(ids)), CheckResult.class).stream()
                .collect(Collectors.toMap(r -> r.id, Function.identity()));
        Map<String, List<RequirementResult>> items = mongo.find(Query.query(where("resultId").in(ids)), RequirementResult.class).stream()
                .sorted(Comparator.comparingInt(i -> i.sortOrder)).collect(Collectors.groupingBy(i -> i.resultId));
        return records.stream().map(r -> new Stored(r, results.get(r.resultId), items.getOrDefault(r.resultId, List.of()))).toList();
    }
}
