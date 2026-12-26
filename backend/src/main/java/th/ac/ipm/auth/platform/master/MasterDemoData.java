package th.ac.ipm.auth.platform.master;

import java.util.List;

/** Demo rows (ข้อมูลสาธิต) for the shared tables Plant, PlantVariety, ProtectionType and ProtectionRecord — the
 *  same plants and varieties as the web page's demo registry (frontend/src/shared/mocks/plantRegistry.js,
 *  countries.js). Not real registry data. Varieties and protection records are used
 *  only by unit tests now: the database gets its varieties from ระบบทะเบียนพันธุ์พืช. Ids of the demo rows are fixed so every start gives the same data. */
public final class MasterDemoData {
    private MasterDemoData() { }
    /** Traits text of every demo variety; with the fixed ids it tells demo rows from the registry's own. */
    static final String DEMO_TRAITS = "ข้อมูลสาธิต";

    private static PlantRecord plant(String id, String name) { PlantRecord p = new PlantRecord(); p.id = id; p.plantName = name; p.description = "ข้อมูลสาธิต"; return p; }
    private static PlantVarietyRecord variety(String id, String plantId, String name) {
        PlantVarietyRecord v = new PlantVarietyRecord(); v.id = id; v.plantId = plantId; v.name = name; v.traits = DEMO_TRAITS;
        return v;
    }
    private static ProtectionRecordRow record(String id, String no, String varietyId, String typeId, String from, String to) {
        ProtectionRecordRow r = new ProtectionRecordRow();
        r.id = id; r.registrationNumber = no; r.registrationStatus = ProtectionRecordRow.ACTIVE; r.varietyId = varietyId; r.protectionTypeId = typeId;
        r.registeredDate = from; r.expiryDate = to;
        return r;
    }

    public static final String TYPE_REG = "7d3f1c2e-0000-4000-8000-000000000001", TYPE_PROT = "7d3f1c2e-0000-4000-8000-000000000002";

    public static List<PlantRecord> plants() {
        return List.of(plant("PLT-000123", "ข้าว"), plant("PLT-000311", "ข้าวโพด"), plant("PLT-000450", "มันสำปะหลัง"),
                plant("PLT-000502", "ทุเรียน"), plant("PLT-000615", "ถั่วเหลือง"), plant("PLT-000720", "อ้อย"),
                plant("PLT-000810", "กัญชง"));
    }
    public static List<PlantVarietyRecord> varieties() {
        return List.of(variety("VAR-123-01", "PLT-000123", "ข้าวพันธุ์ตัวอย่าง ก"), variety("VAR-123-02", "PLT-000123", "ข้าวพันธุ์ตัวอย่าง ข"),
                variety("VAR-123-03", "PLT-000123", "ข้าวพันธุ์พื้นเมืองตัวอย่าง"), variety("VAR-311-01", "PLT-000311", "ข้าวโพดพันธุ์ตัวอย่าง ก"),
                variety("VAR-502-01", "PLT-000502", "ทุเรียนพันธุ์ตัวอย่าง ก"), variety("VAR-502-02", "PLT-000502", "ทุเรียนพันธุ์ตัวอย่าง ข"));
    }
    public static List<ProtectionTypeRecord> types() {
        ProtectionTypeRecord a = new ProtectionTypeRecord(); a.id = TYPE_REG; a.typeName = ProtectionTypeRecord.REGISTRATION; a.description = "พันธุ์ที่ขึ้นทะเบียนแล้ว (ข้อมูลสาธิต)";
        ProtectionTypeRecord b = new ProtectionTypeRecord(); b.id = TYPE_PROT; b.typeName = ProtectionTypeRecord.PROTECTION; b.description = "พันธุ์ที่ได้รับความคุ้มครอง (ข้อมูลสาธิต)";
        return List.of(a, b);
    }
    /** Registered: ข้าว ก, ข้าว ข, ข้าวโพด ก, ทุเรียน ก · protected as well: ข้าว ก, ข้าวโพด ก (same as the web page's demo). */
    public static List<ProtectionRecordRow> records() {
        return List.of(
                record("7d3f1c2e-0000-4000-8000-000000000101", "DEMO-REG-0001", "VAR-123-01", TYPE_REG, "2020-01-15", null),
                record("7d3f1c2e-0000-4000-8000-000000000102", "DEMO-PVP-0001", "VAR-123-01", TYPE_PROT, "2020-03-01", "2040-02-28"),
                record("7d3f1c2e-0000-4000-8000-000000000103", "DEMO-REG-0002", "VAR-123-02", TYPE_REG, "2019-06-10", null),
                record("7d3f1c2e-0000-4000-8000-000000000104", "DEMO-REG-0003", "VAR-311-01", TYPE_REG, "2021-05-20", null),
                record("7d3f1c2e-0000-4000-8000-000000000105", "DEMO-PVP-0002", "VAR-311-01", TYPE_PROT, "2021-08-01", "2041-07-31"),
                record("7d3f1c2e-0000-4000-8000-000000000106", "DEMO-REG-0004", "VAR-502-01", TYPE_REG, "2018-11-01", null));
    }
    /** Country is real reference data now (all ISO countries): {@link CountryReference}. */
    public static List<CountryRecord> countries() { return CountryReference.records(); }
}
