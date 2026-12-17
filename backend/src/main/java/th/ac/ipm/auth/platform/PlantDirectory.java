package th.ac.ipm.auth.platform;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.platform.master.CountryRecord;
import th.ac.ipm.auth.platform.master.MasterDemoData;
import th.ac.ipm.auth.platform.master.PlantRecord;
import th.ac.ipm.auth.platform.master.PlantVarietyRecord;
import th.ac.ipm.auth.platform.master.ProtectionRecordRow;
import th.ac.ipm.auth.platform.master.ProtectionTypeRecord;

/** Read-only plants, varieties (with registration / protection status) and countries, from the shared tables of the
 *  combined database diagram: Plant, PlantVariety, ProtectionType, ProtectionRecord, Country (platform/master).
 *  Those tables belong to ระบบทะเบียนพันธุ์พืช and the platform's central data (other teams); until they exist this backend
 *  fills them with demo data (ข้อมูลสาธิต, see MasterDemoData). The tables are read once and kept in memory. */
@Component
public class PlantDirectory {
    public record Variety(String varietyId, String plantId, String name, boolean registered, boolean isProtected) { }
    public record Country(String countryId, String code, String name) { }
    private record Snapshot(Map<String, String> plants, List<Variety> varieties, List<Country> countries) { }

    private final MongoTemplate mongo;
    private volatile Snapshot data;

    @Autowired
    public PlantDirectory(MongoTemplate mongo) { this.mongo = mongo; }
    private PlantDirectory(Snapshot data) { this.mongo = null; this.data = data; }

    /** The demo data without a database (unit tests). */
    public static PlantDirectory demo() {
        return new PlantDirectory(build(MasterDemoData.plants(), MasterDemoData.varieties(), MasterDemoData.countries(),
                MasterDemoData.types(), MasterDemoData.records()));
    }

    /** Reads the tables again (after the demo data is added). */
    public void reload() { data = null; }

    private Snapshot data() {
        Snapshot d = data;
        if (d == null) {
            d = build(mongo.findAll(PlantRecord.class), mongo.findAll(PlantVarietyRecord.class), mongo.findAll(CountryRecord.class),
                    mongo.findAll(ProtectionTypeRecord.class), mongo.findAll(ProtectionRecordRow.class));
            data = d;
        }
        return d;
    }

    private static Snapshot build(List<PlantRecord> plants, List<PlantVarietyRecord> varieties, List<CountryRecord> countries,
                                  List<ProtectionTypeRecord> types, List<ProtectionRecordRow> records) {
        Map<String, String> typeName = types.stream().collect(Collectors.toMap(t -> t.id, t -> t.typeName));
        String today = LocalDate.now().toString();
        Map<String, Set<String>> active = records.stream()
                .filter(r -> ProtectionRecordRow.ACTIVE.equals(r.registrationStatus) && (r.expiryDate == null || r.expiryDate.compareTo(today) >= 0))
                .collect(Collectors.groupingBy(r -> r.varietyId, Collectors.mapping(r -> typeName.get(r.protectionTypeId), Collectors.toSet())));
        Map<String, String> p = new LinkedHashMap<>();
        plants.stream().sorted(java.util.Comparator.comparing((PlantRecord x) -> x.id)).forEach(x -> p.put(x.id, x.plantName));
        List<Variety> v = new ArrayList<>();
        varieties.stream().sorted(java.util.Comparator.comparing((PlantVarietyRecord x) -> x.id)).forEach(x -> {
            Set<String> kinds = active.getOrDefault(x.id, Set.of());
            v.add(new Variety(x.id, x.plantId, x.name, kinds.contains(ProtectionTypeRecord.REGISTRATION), kinds.contains(ProtectionTypeRecord.PROTECTION)));
        });
        List<Country> c = countries.stream().map(x -> new Country(x.id, x.countryCode, x.countryName)).toList();
        return new Snapshot(p, v, c);
    }

    public boolean plantExists(String plantId) { return plantId != null && data().plants().containsKey(plantId); }
    public String plantName(String plantId) { return data().plants().getOrDefault(plantId, "(ไม่พบในทะเบียนพืช)"); }
    public Map<String, String> plants() { return data().plants(); }
    public List<Variety> varieties(String plantId) { return data().varieties().stream().filter(v -> v.plantId().equals(plantId)).toList(); }
    public Optional<Variety> variety(String varietyId) {
        return data().varieties().stream().filter(v -> v.varietyId().equals(varietyId)).findFirst();
    }
    public boolean hasVarieties(String plantId) { return data().varieties().stream().anyMatch(v -> v.plantId().equals(plantId)); }
    public boolean varietyOfPlant(String plantId, String varietyId) {
        return variety(varietyId).map(v -> v.plantId().equals(plantId)).orElse(false);
    }

    /** Every row of table Country, as stored. */
    public List<Country> countries() { return data().countries(); }
    private Optional<Country> countryByCode(String code) { return data().countries().stream().filter(c -> c.code().equals(code)).findFirst(); }
    public boolean countryExists(String code) { return code != null && countryByCode(code).isPresent(); }
    public String countryName(String code) { return code == null ? null : countryByCode(code).map(Country::name).orElse(code); }
    /** Country code (CN) → Country.CountryId, for RuleScope / CheckRecord / RequirementResult. */
    public String countryId(String code) { return code == null ? null : countryByCode(code).map(Country::countryId).orElse(null); }
    /** Country.CountryId → country code. A stored value that is already a code (rows written before the Country table) is returned as is. */
    public String countryCode(String countryId) {
        if (countryId == null) return null;
        return data().countries().stream().filter(c -> c.countryId().equals(countryId)).map(Country::code).findFirst()
                .orElse(countryExists(countryId) ? countryId : null);
    }
}
