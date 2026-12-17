package th.ac.ipm.auth.platform;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.function.IntSupplier;

/** Running numbers for ids such as R11, PR-011, L8, T7 (table "app_sequences"). */
@Component
public class Sequences {

    @PersistenceContext
    private EntityManager em;

    public Sequences() {
    }

    /** Next number of {@code name}. The first time, the counter starts after {@code currentMax} (ids already stored). */
    @Transactional
    public int next(String name, IntSupplier currentMax) {
        AppSequence seq = em.find(AppSequence.class, name, LockModeType.PESSIMISTIC_WRITE);
        if (seq == null) {
            seq = new AppSequence(name, currentMax.getAsInt() + 1);
            em.persist(seq);
            em.flush();
            return seq.value;
        }
        seq.value = seq.value + 1;
        em.flush();
        return seq.value;
    }

    /** Digits of an id such as R12, PR-012 or REF-3 (0 when none). */
    public static int number(String id) {
        String digits = id == null ? "" : id.replaceAll("\\D", "");
        return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    }
}
