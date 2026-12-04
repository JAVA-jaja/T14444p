package th.ac.ipm.auth.plant.service;

import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import th.ac.ipm.auth.plant.model.PlantSequence;

@Service
public class PlantCodeGenerator {

    public static final String SEQUENCE_KEY = "plant_variety_code";

    private final MongoTemplate mongoTemplate;

    public PlantCodeGenerator(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public String nextCode() {
        Query query = Query.query(Criteria.where("_id").is(SEQUENCE_KEY));
        Update update = new Update().inc("seq", 1L);
        FindAndModifyOptions options = FindAndModifyOptions.options().returnNew(true).upsert(true);

        PlantSequence counter = mongoTemplate.findAndModify(query, update, options, PlantSequence.class);
        long nextSeq = counter != null ? counter.getSeq() : 1L;
        return String.format("PV-%03d", nextSeq);
    }

    public void ensureAtLeast(long minSeq) {
        Query query = Query.query(Criteria.where("_id").is(SEQUENCE_KEY));
        Update update = new Update().max("seq", minSeq);
        FindAndModifyOptions options = FindAndModifyOptions.options().returnNew(true).upsert(true);
        mongoTemplate.findAndModify(query, update, options, PlantSequence.class);
    }
}
