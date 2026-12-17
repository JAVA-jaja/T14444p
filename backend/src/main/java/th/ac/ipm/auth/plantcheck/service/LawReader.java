package th.ac.ipm.auth.plantcheck.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.plantcheck.db.LawRecordEntity;
import th.ac.ipm.auth.plantcheck.db.LawVersionEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** READ ONLY view of the tables of ระบบคลังกฎหมายและมาตรฐาน ("laws", "law_versions"). */
@Component
public class LawReader {

    public record LawState(String code, String name, String status, String updatedAt, int latestNo, String latestAddedAt,
                           String latestEffectiveOn, String latestUpdatedAt) { }

    public record LawInfo(String code, String name, String status, String source, String sourceUrl, Integer versionNo,
                          String publishedOn, String effectiveOn, String changeNote, String updatedAt, String content) { }

    @PersistenceContext
    private EntityManager em;

    public LawReader() {
    }

    /** Law code (L1) → state. */
    public Map<String, LawState> states() {
        Map<String, LawVersionEntity> newest = new LinkedHashMap<>();
        for (LawVersionEntity v : em.createQuery("SELECT v FROM LawVersionEntity v", LawVersionEntity.class).getResultList()) {
            LawVersionEntity cur = newest.get(v.lawId);
            if (cur == null || no(v) > no(cur)) {
                newest.put(v.lawId, v);
            }
        }
        Map<String, LawState> out = new LinkedHashMap<>();
        for (LawRecordEntity law : em.createQuery("SELECT l FROM LawRecordEntity l", LawRecordEntity.class).getResultList()) {
            LawVersionEntity v = newest.get(law.id);
            String code = code(law);
            out.put(code, new LawState(
                    code, law.lawName, law.status, law.updatedAt,
                    v == null ? 0 : no(v),
                    v == null ? null : v.createdAt,
                    v == null ? null : v.effectiveDate,
                    v == null ? null : v.updatedAt
            ));
        }
        return out;
    }

    /** One law by its code (L1) with its newest version. */
    public Optional<LawInfo> law(String code) {
        LawRecordEntity law = byCode(code);
        if (law == null) {
            return Optional.empty();
        }
        List<LawVersionEntity> versions = new ArrayList<>(
                em.createQuery("SELECT v FROM LawVersionEntity v WHERE v.lawId = :lawId", LawVersionEntity.class)
                        .setParameter("lawId", law.id)
                        .getResultList()
        );
        versions.sort(Comparator.comparingInt(LawReader::no));
        LawVersionEntity newest = versions.isEmpty() ? null : versions.get(versions.size() - 1);
        String sourceUrl = versions.stream()
                .filter(v -> "Current".equals(v.versionStatus))
                .map(v -> v.sourceUrl)
                .reduce((a, b) -> b)
                .orElse(newest == null ? null : newest.sourceUrl);
        return Optional.of(new LawInfo(
                code(law), law.lawName, law.status, law.source, sourceUrl,
                newest == null ? null : no(newest),
                newest == null ? null : newest.publishedDate,
                newest == null ? null : newest.effectiveDate,
                newest == null ? null : newest.changeNote,
                newest == null ? null : newest.updatedAt,
                newest == null ? null : newest.fullText
        ));
    }

    /** Law code (L1) → Law.law_Id, or null when there is no such law. */
    public String lawUuid(String code) {
        LawRecordEntity law = byCode(code);
        return law == null ? null : law.id;
    }

    /** Law.law_Id → law code (L1). A stored value that is already a code is returned as is. */
    public String lawCode(String lawUuid) {
        if (lawUuid == null) return null;
        if (lawUuid.matches("L\\d+")) return lawUuid;
        LawRecordEntity law = em.find(LawRecordEntity.class, lawUuid);
        return law == null ? null : code(law);
    }

    private LawRecordEntity byCode(String code) {
        if (code == null || !code.matches("L\\d+")) return null;
        int lawNo = Integer.parseInt(code.substring(1));
        List<LawRecordEntity> list = em.createQuery("SELECT l FROM LawRecordEntity l WHERE l.lawNo = :no", LawRecordEntity.class)
                .setParameter("no", lawNo)
                .getResultList();
        return list.isEmpty() ? null : list.get(0);
    }

    private static String code(LawRecordEntity law) {
        return law.lawNo != null ? "L" + law.lawNo : null;
    }

    static int no(LawVersionEntity v) {
        String n = v.versionNumber;
        String digits = n == null ? "" : n.replaceAll("\\D", "");
        return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    }
}
