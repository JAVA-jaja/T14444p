package th.ac.ipm.application.service;

import static org.springframework.data.mongodb.core.FindAndModifyOptions.options;
import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import th.ac.ipm.application.model.DatabaseSequence;

/** Generates race-free sequential integer IDs backed by MongoDB counters collection. */
@Service
public class SequenceGeneratorService {
    private final MongoOperations mongoOperations;

    public SequenceGeneratorService(MongoOperations mongoOperations) {
        this.mongoOperations = mongoOperations;
    }

    public int nextSequence(String seqName) {
        DatabaseSequence counter = mongoOperations.findAndModify(
                query(where("_id").is(seqName)),
                new Update().inc("seq", 1),
                options().returnNew(true).upsert(true),
                DatabaseSequence.class
        );
        return counter != null ? counter.getSeq() : 1;
    }

    /** Ensures counter is at least minValue (used during initial seed). */
    public void ensureAtLeast(String seqName, int minValue) {
        DatabaseSequence existing = mongoOperations.findById(seqName, DatabaseSequence.class);
        if (existing == null || existing.getSeq() < minValue) {
            mongoOperations.findAndModify(
                    query(where("_id").is(seqName)),
                    new Update().max("seq", minValue),
                    options().returnNew(true).upsert(true),
                    DatabaseSequence.class
            );
        }
    }
}
