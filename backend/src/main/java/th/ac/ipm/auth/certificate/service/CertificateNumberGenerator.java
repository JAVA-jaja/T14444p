package th.ac.ipm.auth.certificate.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import th.ac.ipm.auth.plant.model.PlantSequence;
import th.ac.ipm.auth.plant.repository.PlantSequenceRepository;

import java.time.LocalDate;

@Service
public class CertificateNumberGenerator {

    private final PlantSequenceRepository sequenceRepository;
    private final CertificateStatusCalculator statusCalculator;

    public CertificateNumberGenerator(
            PlantSequenceRepository sequenceRepository,
            CertificateStatusCalculator statusCalculator
    ) {
        this.sequenceRepository = sequenceRepository;
        this.statusCalculator = statusCalculator;
    }

    @Transactional
    public String nextNumber() {
        int buddhistYear = statusCalculator.today().getYear() + 543;
        String key = "certificate_" + buddhistYear;
        PlantSequence counter = lockOrCreate(key);
        long nextSeq = counter.getSeq() + 1L;
        counter.setSeq(nextSeq);
        sequenceRepository.save(counter);
        return String.format("CERT-%d-%05d", buddhistYear, nextSeq);
    }

    @Transactional
    public void ensureAtLeast(int buddhistYear, long minSeq) {
        String key = "certificate_" + buddhistYear;
        PlantSequence counter = lockOrCreate(key);
        if (counter.getSeq() < minSeq) {
            counter.setSeq(minSeq);
            sequenceRepository.save(counter);
        }
    }

    public int currentBuddhistYear() {
        LocalDate today = statusCalculator.today();
        return today.getYear() + 543;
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
