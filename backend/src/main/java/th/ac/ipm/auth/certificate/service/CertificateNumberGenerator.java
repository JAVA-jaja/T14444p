package th.ac.ipm.auth.certificate.service;

import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import th.ac.ipm.auth.plant.model.PlantSequence;

import java.time.LocalDate;

@Service
public class CertificateNumberGenerator {

    private final MongoTemplate mongoTemplate;
    private final CertificateStatusCalculator statusCalculator;

    public CertificateNumberGenerator(MongoTemplate mongoTemplate, CertificateStatusCalculator statusCalculator) {
        this.mongoTemplate = mongoTemplate;
        this.statusCalculator = statusCalculator;
    }

    public String nextNumber() {
        int buddhistYear = statusCalculator.today().getYear() + 543;
        String key = "certificate_" + buddhistYear;

        Query query = Query.query(Criteria.where("_id").is(key));
        Update update = new Update().inc("seq", 1L);
        FindAndModifyOptions options = FindAndModifyOptions.options().returnNew(true).upsert(true);

        PlantSequence counter = mongoTemplate.findAndModify(query, update, options, PlantSequence.class);
        long nextSeq = counter != null ? counter.getSeq() : 1L;
        return String.format("CERT-%d-%05d", buddhistYear, nextSeq);
    }

    public void ensureAtLeast(int buddhistYear, long minSeq) {
        String key = "certificate_" + buddhistYear;
        Query query = Query.query(Criteria.where("_id").is(key));
        Update update = new Update().max("seq", minSeq);
        FindAndModifyOptions options = FindAndModifyOptions.options().returnNew(true).upsert(true);
        mongoTemplate.findAndModify(query, update, options, PlantSequence.class);
    }

    public int currentBuddhistYear() {
        LocalDate today = statusCalculator.today();
        return today.getYear() + 543;
    }
}
