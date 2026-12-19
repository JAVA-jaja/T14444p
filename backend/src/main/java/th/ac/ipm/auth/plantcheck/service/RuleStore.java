package th.ac.ipm.auth.plantcheck.service;

import static org.springframework.data.mongodb.core.query.Criteria.where;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.platform.Sequences;
import th.ac.ipm.auth.platform.PlantDirectory;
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

/** Reads and writes requirements (Requirement + versions) in the tables of the database diagram:
 *  Rule · RuleVersion · RuleScope · RuleDocument · RequiredDocument · LegalReference.
 *  Published versions are never rewritten: only the draft and the newest version get their scopes, documents and
 *  references written again. MongoDB here has no multi-collection transactions, so the Rule row is written first:
 *  its version number makes a concurrent save fail (409) before any other table is touched. */
@Component
public class RuleStore {
    private final MongoTemplate mongo;
    private final PlantDirectory directory;
    private final LawReader laws;

    public RuleStore(MongoTemplate mongo, PlantDirectory directory, LawReader laws) { this.mongo = mongo; this.directory = directory; this.laws = laws; }

    static String uuid() { return UUID.randomUUID().toString(); }

    /* ---------------- read ---------------- */
    public List<Requirement> findAll() {
        return assemble(mongo.findAll(Rule.class));
    }

    /** By display code (R12). */
    public Optional<Requirement> findById(String code) {
        int no = Sequences.number(code);
        if (code == null || !code.equals("R" + no)) return Optional.empty();
        Rule rule = mongo.findOne(Query.query(where("ruleNo").is(no)), Rule.class);
        return rule == null ? Optional.empty() : Optional.of(assemble(List.of(rule)).get(0));
    }

    private List<Requirement> assemble(List<Rule> rules) {
        if (rules.isEmpty()) return new ArrayList<>();
        List<String> ruleIds = rules.stream().map(r -> r.id).toList();
        List<RuleVersion> versions = mongo.find(Query.query(where("ruleId").in(ruleIds)), RuleVersion.class);
        List<String> versionIds = versions.stream().map(v -> v.id).toList();
        Map<String, List<RuleScope>> scopes = group(mongo.find(Query.query(where("ruleVersionId").in(versionIds)), RuleScope.class), s -> s.ruleVersionId);
        Map<String, List<RuleDocument>> docs = group(mongo.find(Query.query(where("ruleVersionId").in(versionIds)), RuleDocument.class), d -> d.ruleVersionId);
        Map<String, List<LegalReferenceRecord>> refs = group(mongo.find(Query.query(where("ruleVersionId").in(versionIds)), LegalReferenceRecord.class), x -> x.ruleVersionId);
        Map<String, RequiredDocumentRecord> docRows = mongo.findAll(RequiredDocumentRecord.class).stream().collect(Collectors.toMap(d -> d.id, d -> d));
        Map<String, List<RuleVersion>> byRule = group(versions, v -> v.ruleId);

        List<Requirement> out = new ArrayList<>();
        for (Rule rule : rules) {
            Requirement r = new Requirement();
            r.uuid = rule.id; r.rev = rule.rev; r.id = "R" + rule.ruleNo; r.code = String.format("PR-%03d", rule.ruleNo);
            for (RuleVersion rv : byRule.getOrDefault(rule.id, List.of())) {
                RequirementVersion v = new RequirementVersion();
                v.uuid = rv.id; v.no = rv.versionNumber; v.status = rv.status == null ? null : rv.status.toLowerCase(java.util.Locale.ROOT); v.title = rv.title; v.jurisdiction = rv.jurisdictionType; // status DRAFT → draft (older rows are lowercase already)
                v.permit = rv.permit; v.checksVarietyStatus = rv.checksVarietyStatus; v.conditions = rv.conditions; v.plainSummary = rv.plainSummary == null ? "" : rv.plainSummary;
                v.effectiveFrom = rv.effectiveFrom == null ? "" : rv.effectiveFrom; v.note = rv.changeNote == null ? "" : rv.changeNote;
                v.createdAt = rv.createdAt; v.createdBy = rv.createdBy; v.publishedAt = rv.publishedAt; v.publishedBy = rv.publishedBy;
                v.endsOn = rv.endsOn; v.endNote = rv.endNote; v.endedAt = rv.endedAt; v.endedBy = rv.endedBy;
                v.lawsReviewedAt = rv.lawsReviewedAt; v.lawsReviewedBy = rv.lawsReviewedBy;
                v.applicability = toApplicability(scopes.getOrDefault(rv.id, List.of()));
                v.documents = docs.getOrDefault(rv.id, List.of()).stream().sorted(Comparator.comparingInt(d -> d.sortOrder))
                        .map(d -> {
                            RequiredDocumentRecord row = docRows.get(d.documentId);
                            return new RequiredDocument(row == null ? "(ไม่พบเอกสาร)" : row.documentName, d.conditionNote == null ? "" : d.conditionNote,
                                    d.isMandatory, row == null ? "" : row.issuingAgency, row == null || row.formUrl == null ? "" : row.formUrl);
                        })
                        .collect(Collectors.toCollection(ArrayList::new));
                List<LegalReferenceRecord> copies = refs.getOrDefault(rv.id, List.of()).stream().sorted(Comparator.comparingInt(x -> x.sortOrder)).toList();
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
        rows.stream().sorted(Comparator.comparingInt(s -> s.rowNo)).forEach(s -> byRow.computeIfAbsent(s.rowNo, k -> new ArrayList<>()).add(s));
        List<Applicability> out = new ArrayList<>();
        for (List<RuleScope> row : byRow.values()) {
            Applicability a = new Applicability();
            a.plantId = row.get(0).plantId;
            Set<String> acts = row.stream().map(s -> s.activityType).collect(Collectors.toSet());
            a.activities = RequirementRules.ACTIVITIES.stream().filter(acts::contains).toList();
            List<String> varieties = distinct(row.stream().map(s -> s.varietyId).toList());
            a.varietyIds = varieties.isEmpty() ? null : varieties;
            List<String> countries = distinct(row.stream().map(s -> directory.countryCode(s.countryId)).toList()); // CountryId → code
            a.countries = countries.isEmpty() ? null : countries;
            out.add(a);
        }
        return out;
    }
    private static List<String> distinct(List<String> xs) { return new ArrayList<>(xs.stream().filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new))); }
    private static <T> Map<String, List<T>> group(Collection<T> xs, java.util.function.Function<T, String> key) {
        return xs.stream().collect(Collectors.groupingBy(key, LinkedHashMap::new, Collectors.toList()));
    }

    /* ---------------- write ---------------- */
    public Requirement insert(Requirement r) { return write(r, true); }
    public Requirement save(Requirement r) { return write(r, false); }

    /** @param full write the scopes/documents/references of every version (new requirement or demo data). */
    public Requirement write(Requirement r, boolean full) {
        if (r.uuid == null) r.uuid = uuid();
        r.versions.forEach(v -> { if (v.uuid == null) v.uuid = uuid(); });
        r.versions.sort(Comparator.comparingInt(v -> v.no));
        RequirementVersion newest = r.versions.get(r.versions.size() - 1);
        RequirementVersion shown = r.versions.stream().filter(v -> "published".equals(v.status)).reduce((a, b) -> b).orElse(newest);

        Rule rule = new Rule();
        rule.id = r.uuid; rule.rev = r.rev; rule.ruleNo = Sequences.number(r.id);
        rule.ruleName = shown.title; rule.description = shown.conditions;
        rule.ruleVersionId = "published".equals(shown.status) ? shown.uuid : null;
        r.rev = mongo.save(rule).rev; // fails with OptimisticLockingFailureException → 409

        Set<String> keep = r.versions.stream().map(v -> v.uuid).collect(Collectors.toSet());
        List<RuleVersion> stored = mongo.find(Query.query(where("ruleId").is(r.uuid)), RuleVersion.class);
        Set<String> alreadyPublished = stored.stream().filter(v -> RequirementRules.PUBLISHED.equalsIgnoreCase(v.status)).map(v -> v.id).collect(Collectors.toSet());
        List<String> gone = stored.stream().map(v -> v.id).filter(id -> !keep.contains(id)).toList();
        if (!gone.isEmpty()) {
            mongo.remove(Query.query(where("_id").in(gone)), RuleVersion.class);
            deleteChildren(gone);
        }

        List<RequirementVersion> published = r.versions.stream().filter(v -> "published".equals(v.status) && !v.effectiveFrom.isBlank())
                .sorted(Comparator.comparing((RequirementVersion v) -> v.effectiveFrom).thenComparingInt(v -> v.no)).toList();
        for (RequirementVersion v : r.versions) {
            RuleVersion rv = new RuleVersion();
            rv.id = v.uuid; rv.ruleId = r.uuid; rv.versionNumber = v.no; rv.status = v.status.toUpperCase(java.util.Locale.ROOT); // RuleStatus: DRAFT | REVIEWED | PUBLISHED
            rv.effectiveFrom = v.effectiveFrom; rv.effectiveTo = effectiveTo(published, v);
            rv.changeNote = v.note; rv.publishedAt = v.publishedAt; rv.title = v.title; rv.jurisdictionType = v.jurisdiction;
            rv.permit = v.permit; rv.conditions = v.conditions; rv.plainSummary = v.plainSummary == null || v.plainSummary.isEmpty() ? null : v.plainSummary; rv.checksVarietyStatus = v.checksVarietyStatus;
            rv.createdAt = v.createdAt; rv.createdBy = v.createdBy; rv.publishedBy = v.publishedBy;
            rv.endsOn = v.endsOn; rv.endNote = v.endNote; rv.endedAt = v.endedAt; rv.endedBy = v.endedBy;
            rv.lawsReviewedAt = v.lawsReviewedAt; rv.lawsReviewedBy = v.lawsReviewedBy;
            mongo.save(rv);
            if (full || RequirementRules.unpublished(v) || (v == newest && !alreadyPublished.contains(v.uuid))) writeChildren(v); // a published version keeps its rows
        }
        return r;
    }

    /** The last day a version is in force: the day before the next published version takes effect, or the end date the
     *  Admin set when that is earlier (null while neither exists). */
    private static String effectiveTo(List<RequirementVersion> published, RequirementVersion v) {
        int i = published.indexOf(v);
        String ends = RequirementRules.blank(v.endsOn) ? null : v.endsOn;
        if (i < 0 || i == published.size() - 1) return ends;
        String next = published.get(i + 1).effectiveFrom;
        String replaced = next.compareTo(v.effectiveFrom) > 0 ? LocalDate.parse(next).minusDays(1).toString() : v.effectiveFrom;
        return ends != null && ends.compareTo(replaced) < 0 ? ends : replaced;
    }

    private void deleteChildren(List<String> versionIds) {
        Query q = Query.query(where("ruleVersionId").in(versionIds));
        mongo.remove(q, RuleScope.class);
        mongo.remove(q, RuleDocument.class);
        mongo.remove(q, LegalReferenceRecord.class);
    }

    private void writeChildren(RequirementVersion v) {
        deleteChildren(List.of(v.uuid));
        List<RuleScope> scopes = new ArrayList<>();
        for (int i = 0; i < v.applicability.size(); i++) {
            Applicability a = v.applicability.get(i);
            List<String> varieties = a.varietyIds == null || a.varietyIds.isEmpty() ? java.util.Collections.singletonList(null) : a.varietyIds;
            List<String> countries = a.countries == null || a.countries.isEmpty() ? java.util.Collections.singletonList(null) : a.countries;
            for (String activity : a.activities) for (String variety : varieties) for (String country : countries) {
                RuleScope s = new RuleScope();
                s.id = uuid(); s.ruleVersionId = v.uuid; s.plantId = a.plantId; s.activityType = activity; s.jurisdictionType = v.jurisdiction;
                s.varietyId = variety; s.countryId = directory.countryId(country); s.rowNo = i; // code → Country.CountryId
                scopes.add(s);
            }
        }
        if (!scopes.isEmpty()) mongo.insertAll(scopes);

        List<RuleDocument> docs = new ArrayList<>();
        for (int i = 0; i < v.documents.size(); i++) {
            RequiredDocument d = v.documents.get(i);
            RuleDocument rd = new RuleDocument();
            rd.id = uuid(); rd.ruleVersionId = v.uuid; rd.documentId = documentId(d.name, d.issuingAgency, d.formUrl); rd.conditionNote = d.note; rd.isMandatory = d.mandatory; rd.sortOrder = i;
            docs.add(rd);
        }
        if (!docs.isEmpty()) mongo.insertAll(docs);

        Map<String, LegalReferenceRecord> list = listRows();
        List<LegalReferenceRecord> copies = new ArrayList<>();
        for (int i = 0; i < v.referenceIds.size(); i++) {
            LegalReferenceRecord src = list.get(v.referenceIds.get(i));
            if (src == null) continue;
            copies.add(copyOf(src, v.uuid, i));
        }
        if (!copies.isEmpty()) mongo.insertAll(copies);
    }

    /** RequiredDocument row of this name (created the first time it is used). The issuing agency belongs to the document
     *  (RequiredDocument.issuingAgency), so the value given with the version being written updates that row. So does the form link. */
    private String documentId(String name, String issuingAgency, String formUrl) {
        String agency = issuingAgency == null || issuingAgency.isBlank() ? null : issuingAgency.trim();
        String form = formUrl == null || formUrl.isBlank() ? null : formUrl.trim();
        RequiredDocumentRecord d = mongo.findOne(Query.query(where("documentName").is(name)), RequiredDocumentRecord.class);
        if (d != null) {
            if (!java.util.Objects.equals(d.issuingAgency, agency) || !java.util.Objects.equals(d.formUrl, form)) {
                d.issuingAgency = agency; d.formUrl = form; mongo.save(d);
            }
            return d.id;
        }
        d = new RequiredDocumentRecord();
        d.id = uuid(); d.documentName = name; d.issuingAgency = agency; d.formUrl = form;
        try {
            return mongo.insert(d).id;
        } catch (DuplicateKeyException e) { // saved at the same moment by someone else
            return mongo.findOne(Query.query(where("documentName").is(name)), RequiredDocumentRecord.class).id;
        }
    }

    private static LegalReferenceRecord copyOf(LegalReferenceRecord src, String versionId, int order) {
        LegalReferenceRecord c = new LegalReferenceRecord();
        c.id = uuid(); c.ruleVersionId = versionId; c.sourceCode = src.code; c.sortOrder = order;
        c.kind = src.kind; c.lawName = src.lawName; c.lawId = src.lawId; c.sourceUrl = src.sourceUrl; c.section = src.section; c.plantId = src.plantId;
        return c;
    }

    /* ---------------- U11: the reference list ---------------- */
    private Map<String, LegalReferenceRecord> listRows() {
        return mongo.find(Query.query(where("ruleVersionId").is(null)).with(Sort.by("code")), LegalReferenceRecord.class).stream()
                .collect(Collectors.toMap(x -> x.code, x -> x, (a, b) -> a, LinkedHashMap::new));
    }
    private LegalReference toReference(LegalReferenceRecord x, String code) {
        LegalReference ref = new LegalReference();
        ref.id = code; ref.kind = x.kind; ref.title = x.lawName; ref.lawId = laws.lawCode(x.lawId); ref.url = x.sourceUrl; // law_Id → L1
        ref.section = x.section == null ? "" : x.section;
        return ref;
    }
    public List<LegalReference> findAllReferences() {
        return listRows().values().stream().map(x -> toReference(x, x.code)).toList();
    }
    /** A law reference must point to a law in ระบบคลังกฎหมายและมาตรฐาน (LegalReference.law_Id → Law). */
    public boolean lawExists(String code) { return laws.lawUuid(code) != null; }
    public boolean referenceExists(String code) {
        return mongo.exists(Query.query(where("ruleVersionId").is(null).and("code").is(code)), LegalReferenceRecord.class);
    }
    public void insertReference(LegalReference ref) {
        LegalReferenceRecord x = new LegalReferenceRecord();
        x.id = uuid(); x.code = ref.id;
        apply(x, ref);
        mongo.insert(x);
    }
    /** Edits the list row and the copies held by drafts; published versions keep the reference they were published with. */
    public void saveReference(LegalReference ref) {
        LegalReferenceRecord x = mongo.findOne(Query.query(where("ruleVersionId").is(null).and("code").is(ref.id)), LegalReferenceRecord.class);
        if (x == null) return;
        apply(x, ref);
        mongo.save(x);
        List<String> drafts = mongo.find(Query.query(where("status").in("DRAFT", "REVIEWED", RequirementRules.DRAFT, RequirementRules.REVIEWED)), RuleVersion.class).stream().map(v -> v.id).toList();
        for (LegalReferenceRecord c : mongo.find(Query.query(where("ruleVersionId").in(drafts).and("sourceCode").is(ref.id)), LegalReferenceRecord.class)) {
            apply(c, ref);
            mongo.save(c);
        }
    }
    private void apply(LegalReferenceRecord x, LegalReference ref) {
        x.kind = ref.kind; x.lawName = ref.title; x.lawId = laws.lawUuid(ref.lawId); x.sourceUrl = ref.url; // L1 → Law.law_Id
        x.section = ref.section == null || ref.section.isBlank() ? null : ref.section.trim();
    }
}
