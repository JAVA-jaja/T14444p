package th.ac.ipm.auth.plantcheck.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import th.ac.ipm.auth.plantcheck.db.CheckRecord;
import th.ac.ipm.auth.plantcheck.db.CheckResult;
import th.ac.ipm.auth.plantcheck.db.RequirementResult;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Saved checks in PostgreSQL: CheckRecord 1–1 CheckResult 1–0..* RequirementResult. */
@Component
public class CheckStore {
    /** One saved check as stored. */
    public record Stored(CheckRecord record, CheckResult result, List<RequirementResult> items) { }

    @PersistenceContext
    private EntityManager em;

    public CheckStore() {
    }

    /** Writes the result first, then the record that points to it inside one transaction. */
    @Transactional
    public Stored save(Stored s) {
        s.result().id = RuleStore.uuid();
        em.persist(s.result());
        for (int i = 0; i < s.items().size(); i++) {
            RequirementResult it = s.items().get(i);
            it.id = RuleStore.uuid();
            it.resultId = s.result().id;
            it.sortOrder = i;
            em.persist(it);
        }
        s.record().id = RuleStore.uuid();
        s.record().resultId = s.result().id;
        em.persist(s.record());
        return s;
    }

    /** The user's checks, newest first. */
    public List<Stored> findByUser(String userId) {
        List<CheckRecord> records = em.createQuery(
                        "SELECT r FROM CheckRecord r WHERE r.userId = :userId ORDER BY r.savedAt DESC",
                        CheckRecord.class)
                .setParameter("userId", userId)
                .getResultList();
        return withResults(records);
    }

    public Optional<Stored> find(String id, String userId) {
        List<CheckRecord> found = em.createQuery(
                        "SELECT r FROM CheckRecord r WHERE r.id = :id AND r.userId = :userId",
                        CheckRecord.class)
                .setParameter("id", id)
                .setParameter("userId", userId)
                .getResultList();
        return found.isEmpty() ? Optional.empty() : Optional.of(withResults(found).get(0));
    }

    private List<Stored> withResults(List<CheckRecord> records) {
        if (records.isEmpty()) {
            return List.of();
        }
        List<String> ids = records.stream().map(r -> r.resultId).toList();
        Map<String, CheckResult> results = em.createQuery(
                        "SELECT r FROM CheckResult r WHERE r.id IN :ids",
                        CheckResult.class)
                .setParameter("ids", ids)
                .getResultList()
                .stream()
                .collect(Collectors.toMap(r -> r.id, Function.identity()));
        Map<String, List<RequirementResult>> items = em.createQuery(
                        "SELECT i FROM RequirementResult i WHERE i.resultId IN :ids",
                        RequirementResult.class)
                .setParameter("ids", ids)
                .getResultList()
                .stream()
                .sorted(Comparator.comparingInt(i -> i.sortOrder))
                .collect(Collectors.groupingBy(i -> i.resultId));
        return records.stream()
                .map(r -> new Stored(r, results.get(r.resultId), items.getOrDefault(r.resultId, List.of())))
                .toList();
    }
}
