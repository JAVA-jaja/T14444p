package th.ac.ipm.auth.plant.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import th.ac.ipm.auth.plant.model.PlantSequence;
import th.ac.ipm.auth.plant.repository.PlantSequenceRepository;

@Service
public class PlantCodeGenerator {

    public static final String SEQUENCE_KEY = "plant_variety_code";

    private final PlantSequenceRepository sequenceRepository;

    public PlantCodeGenerator(PlantSequenceRepository sequenceRepository) {
        this.sequenceRepository = sequenceRepository;
    }

    @Transactional
    public String nextCode() {
        PlantSequence counter = lockOrCreate(SEQUENCE_KEY);
        long nextSeq = counter.getSeq() + 1L;
        counter.setSeq(nextSeq);
        sequenceRepository.save(counter);
        return String.format("PV-%03d", nextSeq);
    }

    @Transactional
    public void ensureAtLeast(long minSeq) {
        PlantSequence counter = lockOrCreate(SEQUENCE_KEY);
        if (counter.getSeq() < minSeq) {
            counter.setSeq(minSeq);
            sequenceRepository.save(counter);
        }
    }

    private PlantSequence lockOrCreate(String key) {
        return sequenceRepository.findWithLockById(key).orElseGet(() -> {
            try {
                return sequenceRepository.saveAndFlush(new PlantSequence(key, 0L));
            } catch (DataIntegrityViolationException e) {
                return sequenceRepository.findWithLockById(key).orElseThrow(() -> e);
            }
        });
    }
}
