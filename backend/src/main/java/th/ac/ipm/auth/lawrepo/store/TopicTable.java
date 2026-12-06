package th.ac.ipm.auth.lawrepo.store;

import static org.springframework.data.mongodb.core.query.Criteria.where;

import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.lawrepo.db.TopicRecord;
import th.ac.ipm.auth.lawrepo.model.Topic;
import th.ac.ipm.auth.platform.Sequences;

/** Topics in table Topic (display code T1 = topicNo 1). */
@Component
public class TopicTable {
    private final MongoTemplate mongo;

    public TopicTable(MongoTemplate mongo) { this.mongo = mongo; }

    private static Topic toTopic(TopicRecord r) {
        Topic t = new Topic("T" + r.topicNo, r.topicName);
        t.uuid = r.id;
        return t;
    }
    private TopicRecord byCode(String code) {
        int no = Sequences.number(code);
        if (code == null || !code.equals("T" + no)) return null;
        return mongo.findOne(Query.query(where("topicNo").is(no)), TopicRecord.class);
    }

    public long count() { return mongo.count(new Query(), TopicRecord.class); }
    public List<Topic> findAll() { return new java.util.ArrayList<>(mongo.findAll(TopicRecord.class).stream().map(TopicTable::toTopic).toList()); }
    public Optional<Topic> findById(String code) { return Optional.ofNullable(byCode(code)).map(TopicTable::toTopic); }
    public boolean existsById(String code) { return byCode(code) != null; }

    public Topic save(Topic t) {
        TopicRecord r = byCode(t.id);
        if (r == null) { r = new TopicRecord(); r.id = LawTable.uuid(); r.topicNo = Sequences.number(t.id); }
        r.topicName = t.name;
        mongo.save(r);
        t.uuid = r.id;
        return t;
    }
    public void saveAll(List<Topic> all) { all.forEach(this::save); }
}
