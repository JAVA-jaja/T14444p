package th.ac.ipm.auth.plantcheck.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import th.ac.ipm.auth.platform.PlantDirectory;
import th.ac.ipm.auth.platform.Sequences;
import th.ac.ipm.auth.plantcheck.db.LegalReferenceRecord;
import th.ac.ipm.auth.plantcheck.db.RequiredDocumentRecord;
import th.ac.ipm.auth.plantcheck.db.Rule;
import th.ac.ipm.auth.plantcheck.db.RuleDocument;
import th.ac.ipm.auth.plantcheck.db.RuleScope;
import th.ac.ipm.auth.plantcheck.db.RuleVersion;
import th.ac.ipm.auth.plantcheck.model.Applicability;
import th.ac.ipm.auth.plantcheck.model.LegalReference;
import th.ac.ipm.auth.plantcheck.model.RequiredDocument;
import th.ac.ipm.auth.plantcheck.model.Requirement;
import th.ac.ipm.auth.plantcheck.model.RequirementVersion;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Reads and writes requirements (Requirement + versions) in PostgreSQL via JPA/EntityManager. */
@Component
public class RuleStore {

    @PersistenceContext
    private EntityManager em;
    private final PlantDirectory directory;
    private final LawReader laws;

    public RuleStore(PlantDirectory directory, LawReader laws) {
        this.directory = directory;
        this.laws = laws;
    }

    static String uuid() { return UUID.randomUUID().toString(); }

    /* ---------------- read ---------------- */
    public List<Requirement> findAll() {
        return assemble(em.createQuery("SELECT r FROM Rule r", Rule.class).getResultList());
    }

    /** By display code (R12). */
    public Optional<Requirement> findById(String code) {
        int no = Sequences.number(code);
        if (code == null || !code.equals("R" + no)) return Optional.empty();
        List<Rule> found = em.createQuery("SELECT r FROM Rule r WHERE r.ruleNo = :no", Rule.class)
                .setParameter("no", no)
                .getResultList();
        return found.isEmpty() ? Optional.empty() : Optional.of(assemble(found).get(0));
    }

    private List<Requirement> assemble(List<Rule> rules) {
        if (rules.isEmpty()) return new ArrayList<>();
        List<String> ruleIds = rules.stream().map(r -> r.id).toList();
        List<RuleVersion> versions = em.createQuery(
                        "SELECT v FROM RuleVersion v WHERE v.ruleId IN :ids", RuleVersion.class)
                .setParameter("ids", ruleIds)
                .getResultList();
        List<String> versionIds = versions.stream().map(v -> v.id).toList();

        Map<String, List<RuleScope>> scopes = versionIds.isEmpty() ? Map.of() : group(
                em.createQuery("SELECT s FROM RuleScope s WHERE s.ruleVersionId IN :ids", RuleScope.class)
                        .setParameter("ids", versionIds).getResultList(),
                s -> s.ruleVersionId);
        Map<String, List<RuleDocument>> docs = versionIds.isEmpty() ? Map.of() : group(
                em.createQuery("SELECT d FROM RuleDocument d WHERE d.ruleVersionId IN :ids", RuleDocument.class)
                        .setParameter("ids", versionIds).getResultList(),
                d -> d.ruleVersionId);
        Map<String, List<LegalReferenceRecord>> refs = versionIds.isEmpty() ? Map.of() : group(
                em.createQuery("SELECT x FROM LegalReferenceRecord x WHERE x.ruleVersionId IN :ids", LegalReferenceRecord.class)
                        .setParameter("ids", versionIds).getResultList(),
                x -> x.ruleVersionId);
        Map<String, RequiredDocumentRecord> docRows = em.createQuery(
                        "SELECT d FROM RequiredDocumentRecord d", RequiredDocumentRecord.class)
                .getResultList().stream().collect(Collectors.toMap(d -> d.id, d -> d));
        Map<String, List<RuleVersion>> byRule = group(versions, v -> v.ruleId);

        List<Requirement> out = new ArrayList<>();
        for (Rule rule : rules) {
            Requirement r = new Requirement();
            r.uuid = rule.id; r.rev = rule.rev; r.id = "R" + rule.ruleNo; r.code = String.format("PR-%03d", rule.ruleNo);
            for (RuleVersion rv : byRule.getOrDefault(rule.id, List.of())) {
                RequirementVersion v = new RequirementVersion();
                v.uuid = rv.id; v.no = rv.versionNumber;
                v.status = rv.status == null ? null : rv.status.toLowerCase(Locale.ROOT);
                v.title = rv.title; v.jurisdiction = rv.jurisdictionType;
                v.permit = rv.permit; v.checksVarietyStatus = rv.checksVarietyStatus;
                v.conditions = rv.conditions; v.plainSummary = rv.plainSummary == null ? "" : rv.plainSummary;
                v.effectiveFrom = rv.effectiveFrom == null ? "" : rv.effectiveFrom;
                v.note = rv.changeNote == null ? "" : rv.changeNote;
                v.createdAt = rv.createdAt; v.createdBy = rv.createdBy;
                v.publishedAt = rv.publishedAt; v.publishedBy = rv.publishedBy;
                v.lawsReviewedAt = rv.lawsReviewedAt; v.lawsReviewedBy = rv.lawsReviewedBy;
                v.applicability = toApplicability(scopes.getOrDefault(rv.id, List.of()));
                v.documents = docs.getOrDefault(rv.id, List.of()).stream()
                        .sorted(Comparator.comparingInt(d -> d.sortOrder))
                        .map(d -> {
                            RequiredDocumentRecord row = docRows.get(d.documentId);
                            return new RequiredDocument(
                                    row == null ? "(ไม่พบเอกสาร)" : row.documentName,
                                    d.conditionNote == null ? "" : d.conditionNote,
                                    d.isMandatory,
                                    row == null ? "" : row.issuingAgency,
                                    row == null || row.formUrl == null ? "" : row.formUrl);
                        })
                        .collect(Collectors.toCollection(ArrayList::new));
                List<LegalReferenceRecord> copies = refs.getOrDefault(rv.id, List.of()).stream()
                        .sorted(Comparator.comparingInt(x -> x.sortOrder)).toList();
                v.referenceIds = copies.stream().map(x -> x.sourceCode).collect(Collectors.toCollection(ArrayList::new));
                v.referenceCopies = copies.stream().map(x -> toReference(x, x.sourceCode)).toList();
                r.versions.add(v);
            }
            r.versions.sort(Comparator.comparingInt(v -> v.no));
            out.add(r);
        }
        return out;
    }

    /** Scope rows back to the rows of the U9 screen (one per rowNo). */
    private List<Applicability> toApplicability(List<RuleScope> rows) {
        Map<Integer, List<RuleScope>> byRow = new LinkedHashMap<>();
        rows.stream().sorted(Comparator.comparingInt(s -> s.rowNo))
                .forEach(s -> byRow.computeIfAbsent(s.rowNo, k -> new ArrayList<>()).add(s));
        List<Applicability> out = new ArrayList<>();
        for (List<RuleScope> row : byRow.values()) {
            Applicability a = new Applicability();
            a.plantId = row.get(0).plantId;
            Set<String> acts = row.stream().map(s -> s.activityType).collect(Collectors.toSet());
            a.activities = RequirementRules.ACTIVITIES.stream().filter(acts::contains).toList();
            List<String> varieties = distinct(row.stream().map(s -> s.varietyId).toList());
            a.varietyIds = varieties.isEmpty() ? null : varieties;
            List<String> countries = distinct(row.stream().map(s -> directory.countryCode(s.countryId)).toList());
            a.countries = countries.isEmpty() ? null : countries;
            out.add(a);
        }
        return out;
    }

    private static List<String> distinct(List<String> xs) {
        return new ArrayList<>(xs.stream().filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new)));
    }

    private static <T> Map<String, List<T>> group(Collection<T> xs, java.util.function.Function<T, String> key) {
        return xs.stream().collect(Collectors.groupingBy(key, LinkedHashMap::new, Collectors.toList()));
    }

    /* ---------------- write ---------------- */
    @Transactional
    public Requirement insert(Requirement r) { return write(r, true); }

    @Transactional
    public Requirement save(Requirement r) { return write(r, false); }

    /** @param full write the scopes/documents/references of every version (new requirement or demo data). */
    @Transactional
    public Requirement write(Requirement r, boolean full) {
        if (r.uuid == null) r.uuid = uuid();
        r.versions.forEach(v -> { if (v.uuid == null) v.uuid = uuid(); });
        r.versions.sort(Comparator.comparingInt(v -> v.no));
        RequirementVersion newest = r.versions.get(r.versions.size() - 1);
        RequirementVersion shown = r.versions.stream().filter(v -> "published".equals(v.status)).reduce((a, b) -> b).orElse(newest);

        Rule rule = new Rule();
        rule.id = r.uuid;
        rule.rev = r.rev;
        rule.ruleNo = Sequences.number(r.id);
        rule.ruleName = shown.title;
        rule.description = shown.conditions;
        rule.ruleVersionId = "published".equals(shown.status) ? shown.uuid : null;
        if (rule.rev == null && em.find(Rule.class, rule.id) == null) {
            em.persist(rule);
        } else {
            rule = em.merge(rule); // checks @Version rev -> OptimisticLockingFailureException -> 409
        }
        em.flush();
        r.rev = rule.rev;

        Set<String> keep = r.versions.stream().map(v -> v.uuid).collect(Collectors.toSet());
        List<String> gone = em.createQuery("SELECT v.id FROM RuleVersion v WHERE v.ruleId = :ruleId", String.class)
                .setParameter("ruleId", r.uuid)
                .getResultList()
                .stream().filter(id -> !keep.contains(id)).toList();
        if (!gone.isEmpty()) {
            em.createQuery("DELETE FROM RuleVersion v WHERE v.id IN :ids").setParameter("ids", gone).executeUpdate();
            deleteChildren(gone);
        }

        List<RequirementVersion> published = r.versions.stream()
                .filter(v -> "published".equals(v.status) && !v.effectiveFrom.isBlank())
                .sorted(Comparator.comparing((RequirementVersion v) -> v.effectiveFrom).thenComparingInt(v -> v.no))
                .toList();
        for (RequirementVersion v : r.versions) {
            RuleVersion rv = new RuleVersion();
            rv.id = v.uuid; rv.ruleId = r.uuid; rv.versionNumber = v.no;
            rv.status = v.status.toUpperCase(Locale.ROOT);
            rv.effectiveFrom = v.effectiveFrom; rv.effectiveTo = effectiveTo(published, v);
            rv.changeNote = v.note; rv.publishedAt = v.publishedAt; rv.title = v.title;
            rv.jurisdictionType = v.jurisdiction; rv.permit = v.permit; rv.conditions = v.conditions;
            rv.plainSummary = v.plainSummary == null || v.plainSummary.isEmpty() ? null : v.plainSummary;
            rv.checksVarietyStatus = v.checksVarietyStatus;
            rv.createdAt = v.createdAt; rv.createdBy = v.createdBy; rv.publishedBy = v.publishedBy;
            rv.lawsReviewedAt = v.lawsReviewedAt; rv.lawsReviewedBy = v.lawsReviewedBy;
            em.merge(rv);
            if (full || RequirementRules.unpublished(v) || v == newest) writeChildren(v);
        }
        return r;
    }

    private static String effectiveTo(List<RequirementVersion> published, RequirementVersion v) {
        int i = published.indexOf(v);
        if (i < 0 || i == published.size() - 1) return null;
        String next = published.get(i + 1).effectiveFrom;
        return next.compareTo(v.effectiveFrom) > 0 ? LocalDate.parse(next).minusDays(1).toString() : v.effectiveFrom;
    }

    private void deleteChildren(List<String> versionIds) {
        if (versionIds.isEmpty()) return;
        em.createQuery("DELETE FROM RuleScope s WHERE s.ruleVersionId IN :ids").setParameter("ids", versionIds).executeUpdate();
        em.createQuery("DELETE FROM RuleDocument d WHERE d.ruleVersionId IN :ids").setParameter("ids", versionIds).executeUpdate();
        em.createQuery("DELETE FROM LegalReferenceRecord l WHERE l.ruleVersionId IN :ids").setParameter("ids", versionIds).executeUpdate();
    }

    private void writeChildren(RequirementVersion v) {
        deleteChildren(List.of(v.uuid));
        for (int i = 0; i < v.applicability.size(); i++) {
            Applicability a = v.applicability.get(i);
            List<String> varieties = a.varietyIds == null || a.varietyIds.isEmpty() ? Collections.singletonList(null) : a.varietyIds;
            List<String> countries = a.countries == null || a.countries.isEmpty() ? Collections.singletonList(null) : a.countries;
            for (String activity : a.activities) {
                for (String variety : varieties) {
                    for (String country : countries) {
                        RuleScope s = new RuleScope();
                        s.id = uuid(); s.ruleVersionId = v.uuid; s.plantId = a.plantId; s.activityType = activity;
                        s.jurisdictionType = v.jurisdiction; s.varietyId = variety;
                        s.countryId = directory.countryId(country); s.rowNo = i;
                        em.persist(s);
                    }
                }
            }
        }

        for (int i = 0; i < v.documents.size(); i++) {
            RequiredDocument d = v.documents.get(i);
            RuleDocument rd = new RuleDocument();
            rd.id = uuid(); rd.ruleVersionId = v.uuid;
            rd.documentId = documentId(d.name, d.issuingAgency, d.formUrl);
            rd.conditionNote = d.note; rd.isMandatory = d.mandatory; rd.sortOrder = i;
            em.persist(rd);
        }

        Map<String, LegalReferenceRecord> list = listRows();
        for (int i = 0; i < v.referenceIds.size(); i++) {
            LegalReferenceRecord src = list.get(v.referenceIds.get(i));
            if (src != null) {
                em.persist(copyOf(src, v.uuid, i));
            }
        }
    }

    private String documentId(String name, String issuingAgency, String formUrl) {
        String agency = issuingAgency == null || issuingAgency.isBlank() ? null : issuingAgency.trim();
        String form = formUrl == null || formUrl.isBlank() ? null : formUrl.trim();
        List<RequiredDocumentRecord> existing = em.createQuery(
                        "SELECT d FROM RequiredDocumentRecord d WHERE d.documentName = :name",
                        RequiredDocumentRecord.class)
                .setParameter("name", name)
                .getResultList();
        if (!existing.isEmpty()) {
            RequiredDocumentRecord d = existing.get(0);
            if (!Objects.equals(d.issuingAgency, agency) || !Objects.equals(d.formUrl, form)) {
                d.issuingAgency = agency;
                d.formUrl = form;
                em.merge(d);
            }
            return d.id;
        }
        RequiredDocumentRecord d = new RequiredDocumentRecord();
        d.id = uuid(); d.documentName = name; d.issuingAgency = agency; d.formUrl = form;
        em.persist(d);
        em.flush();
        return d.id;
    }

    private static LegalReferenceRecord copyOf(LegalReferenceRecord src, String versionId, int order) {
        LegalReferenceRecord c = new LegalReferenceRecord();
        c.id = uuid(); c.ruleVersionId = versionId; c.sourceCode = src.code; c.sortOrder = order;
        c.kind = src.kind; c.lawName = src.lawName; c.lawId = src.lawId;
        c.sourceUrl = src.sourceUrl; c.section = src.section; c.plantId = src.plantId;
        return c;
    }

    /* ---------------- U11: the reference list ---------------- */
    private Map<String, LegalReferenceRecord> listRows() {
        return em.createQuery(
                        "SELECT l FROM LegalReferenceRecord l WHERE l.ruleVersionId IS NULL ORDER BY l.code ASC",
                        LegalReferenceRecord.class)
                .getResultList().stream()
                .collect(Collectors.toMap(x -> x.code, x -> x, (a, b) -> a, LinkedHashMap::new));
    }

    private LegalReference toReference(LegalReferenceRecord x, String code) {
        LegalReference ref = new LegalReference();
        ref.id = code; ref.kind = x.kind; ref.title = x.lawName;
        ref.lawId = laws.lawCode(x.lawId); ref.url = x.sourceUrl;
        ref.section = x.section == null ? "" : x.section;
        return ref;
    }

    public List<LegalReference> findAllReferences() {
        return listRows().values().stream().map(x -> toReference(x, x.code)).toList();
    }

    public boolean lawExists(String code) { return laws.lawUuid(code) != null; }

    public boolean referenceExists(String code) {
        return em.createQuery(
                        "SELECT COUNT(l) FROM LegalReferenceRecord l WHERE l.ruleVersionId IS NULL AND l.code = :code",
                        Long.class)
                .setParameter("code", code)
                .getSingleResult() > 0;
    }

    @Transactional
    public void insertReference(LegalReference ref) {
        LegalReferenceRecord x = new LegalReferenceRecord();
        x.id = uuid(); x.code = ref.id;
        apply(x, ref);
        em.persist(x);
    }

    @Transactional
    public void saveReference(LegalReference ref) {
        List<LegalReferenceRecord> list = em.createQuery(
                        "SELECT l FROM LegalReferenceRecord l WHERE l.ruleVersionId IS NULL AND l.code = :code",
                        LegalReferenceRecord.class)
                .setParameter("code", ref.id)
                .getResultList();
        if (list.isEmpty()) return;
        LegalReferenceRecord x = list.get(0);
        apply(x, ref);
        em.merge(x);

        List<String> drafts = em.createQuery(
                        "SELECT v.id FROM RuleVersion v WHERE v.status IN :statuses", String.class)
                .setParameter("statuses", List.of("DRAFT", "REVIEWED", RequirementRules.DRAFT, RequirementRules.REVIEWED))
                .getResultList();
        if (drafts.isEmpty()) return;
        for (LegalReferenceRecord c : em.createQuery(
                        "SELECT l FROM LegalReferenceRecord l WHERE l.ruleVersionId IN :drafts AND l.sourceCode = :code",
                        LegalReferenceRecord.class)
                .setParameter("drafts", drafts)
                .setParameter("code", ref.id)
                .getResultList()) {
            apply(c, ref);
            em.merge(c);
        }
    }

    private void apply(LegalReferenceRecord x, LegalReference ref) {
        x.kind = ref.kind; x.lawName = ref.title; x.lawId = laws.lawUuid(ref.lawId); x.sourceUrl = ref.url;
        x.section = ref.section == null || ref.section.isBlank() ? null : ref.section.trim();
    }
}
