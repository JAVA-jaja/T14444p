package th.ac.ipm.auth.plant.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.platform.PlantDirectory;
import th.ac.ipm.auth.plant.model.FieldChange;
import th.ac.ipm.auth.plant.model.PlantStatus;
import th.ac.ipm.auth.plant.model.PlantVariety;
import th.ac.ipm.auth.plant.model.PlantVarietyHistory;
import th.ac.ipm.auth.plant.repository.PlantVarietyHistoryRepository;
import th.ac.ipm.auth.plant.repository.PlantVarietyRepository;
import th.ac.ipm.auth.plant.service.PlantCodeGenerator;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@Profile({"dev", "default"})
@ConditionalOnProperty(name = "app.plant.seed.enabled", havingValue = "true", matchIfMissing = true)
public class PlantDataSeeder implements CommandLineRunner {

    private final PlantVarietyRepository plantRepository;
    private final PlantVarietyHistoryRepository historyRepository;
    private final PlantCodeGenerator codeGenerator;
    private final PlantDirectory plantDirectory;

    public PlantDataSeeder(
            PlantVarietyRepository plantRepository,
            PlantVarietyHistoryRepository historyRepository,
            PlantCodeGenerator codeGenerator,
            ObjectProvider<PlantDirectory> plantDirectoryProvider
    ) {
        this.plantRepository = plantRepository;
        this.historyRepository = historyRepository;
        this.codeGenerator = codeGenerator;
        this.plantDirectory = plantDirectoryProvider.getIfAvailable();
    }

    @Override
    public void run(String... args) {
        if (plantRepository.existsByCode("PV-001")) {
            codeGenerator.ensureAtLeast(maxExistingCodeNumber());
            return;
        }

        Instant now = Instant.now();

        PlantVariety p1 = buildPlant(
                "PV-001", "ข้าวหอมมะลิ 105", "ข้าว", PlantStatus.NATIVE, "PLT-000123",
                "เมล็ดเรียวยาว ใส ท้องไข่น้อย มีกลิ่นหอมคล้ายใบเตยตามธรรมชาติ เมื่อหุงสุกเมล็ดอ่อนนุ่มและเหนียวปานกลาง",
                "อำเภอบางคล้า จังหวัดฉะเชิงเทรา", "120 วัน (นาปี)",
                "ต้านทานโรคใบไหม้และโรคขอบใบแห้งระดับปานกลาง อ่อนแอต่อเพลี้ยกระโดดสีน้ำตาล",
                "พันธุ์พื้นเมืองทั่วไป เกษตรกรสามารถเก็บเมล็ดพันธุ์ไว้ปลูกต่อได้ตามกฎหมายคุ้มครองพันธุ์พืช",
                now.minus(30, ChronoUnit.DAYS), now.minus(30, ChronoUnit.DAYS)
        );

        PlantVariety p2 = buildPlant(
                "PV-002", "ข้าวโพดหวานไฮบริกซ์ 3", "ข้าวโพด", PlantStatus.NEW_REGISTERED, "PLT-000311",
                "ฝักขนาดใหญ่สม่ำเสมอ เมล็ดสีเหลืองสด เรียงแถวเต็มถึงปลายฝัก รสชาติหวานกรอบ เปลือกเมล็ดบาง",
                "ศูนย์วิจัยพืชไร่นครสวรรค์", "70–75 วันหลังปลูก",
                "ต้านทานโรคราน้ำค้างและโรคใบไหม้แผลใหญ่ได้ดี",
                "พันธุ์พืชใหม่ที่ได้รับการจดทะเบียนคุ้มครองสิทธิ ห้ามผลิตหรือจำหน่ายเมล็ดพันธุ์เพื่อการค้าโดยไม่ได้รับอนุญาต",
                now.minus(20, ChronoUnit.DAYS), now.minus(20, ChronoUnit.DAYS)
        );

        PlantVariety p3 = buildPlant(
                "PV-003", "มันสำปะหลัง เกษตรศาสตร์ 50", "มันสำปะหลัง", PlantStatus.NATIVE, "PLT-000450",
                "ทรงต้นตั้งตรง แตกกิ่งน้อย ให้ผลผลิตหัวสดสูง ปริมาณแป้งเฉลี่ย 25–28% ทนแล้งได้ดี",
                "มหาวิทยาลัยเกษตรศาสตร์ และกรมวิชาการเกษตร", "8–12 เดือน",
                "ทนทานต่อโรคใบด่างมันสำปะหลังระดับเริ่มต้นและไรแดงหม่อนปานกลาง",
                "พันธุ์พื้นเมืองและพันธุ์รับรองเพื่อการส่งเสริมการเกษตร สามารถขยายพันธุ์เพื่อใช้ในแปลงของตนได้",
                now.minus(15, ChronoUnit.DAYS), now.minus(15, ChronoUnit.DAYS)
        );

        PlantVariety p4 = buildPlant(
                "PV-004", "ทุเรียนหมอนทองคัดพิเศษ", "ผลไม้", PlantStatus.CONTROLLED, "PLT-000502",
                "ผลทรงยาว หนามแหลมถี่ เนื้อสีเหลืองอ่อน หนา แห้งละเอียด กลิ่นหอมละมุน รสหวานมัน",
                "จังหวัดนนทบุรี และจังหวัดจันทบุรี", "120–130 วันหลังดอกบาน",
                "อ่อนแอต่อโรครากเน่าโคนเน่าจากเชื้อ Phytophthora ต้องควบคุมการระบายน้ำอย่างเคร่งครัด",
                "พันธุ์ควบคุม: การส่งออกกิ่งพันธุ์และต้นพันธุ์ออกนอกราชอาณาจักรต้องได้รับหนังสืออนุญาตจากพนักงานเจ้าหน้าที่",
                now.minus(10, ChronoUnit.DAYS), now.minus(2, ChronoUnit.DAYS)
        );

        PlantVariety p5 = buildPlant(
                "PV-005", "กัญชงพันธุ์อาร์พีเอฟ 3", "พืชควบคุม", PlantStatus.CONTROLLED, null,
                "ลำต้นสูงตรง แตกกิ่งต่ำน้อย ให้ผลผลิตเส้นใยยาวเหนียว ปริมาณ THC ต่ำกว่า 1.0%",
                "สถาบันวิจัยและพัฒนาพื้นที่สูง (องค์การมหาชน)", "90–110 วันหลังปลูก",
                "ทนทานต่อสภาพอากาศเย็นและโรคใบจุดในพื้นที่สูงได้ดี",
                "พันธุ์ควบคุมเฉพาะ: ผู้เพาะปลูก จำหน่าย หรือนำเข้าเมล็ดพันธุ์ต้องได้รับใบอนุญาตจากหน่วยงานที่รับผิดชอบ",
                now.minus(5, ChronoUnit.DAYS), now.minus(1, ChronoUnit.DAYS)
        );

        List<PlantVariety> saved = plantRepository.saveAll(List.of(p1, p2, p3, p4, p5));

        if (historyRepository.count() == 0) {
            PlantVariety savedP4 = saved.get(3);
            PlantVariety savedP5 = saved.get(4);

            Map<String, FieldChange> diffP4 = new LinkedHashMap<>();
            diffP4.put("status", new FieldChange("NATIVE", "CONTROLLED"));
            diffP4.put("legalRestrictions", new FieldChange(
                    "พันธุ์พืชอนุรักษ์เพื่อการขยายพันธุ์ในประเทศ",
                    savedP4.getLegalRestrictions()
            ));

            PlantVarietyHistory h4 = new PlantVarietyHistory();
            h4.setVarietyId(savedP4.getId());
            h4.setOfficerId("VERIFIER-001");
            h4.setOfficerName("วิภา ตรวจดี");
            h4.setAction("STATUS_CHANGE");
            h4.setChangedData(diffP4);
            h4.setUpdatedAt(now.minus(2, ChronoUnit.DAYS));

            Map<String, FieldChange> diffP5 = new LinkedHashMap<>();
            diffP5.put("harvestPeriod", new FieldChange("100 วัน", "90–110 วันหลังปลูก"));
            diffP5.put("legalRestrictions", new FieldChange(
                    "ต้องแจ้งขึ้นทะเบียนแปลงเพาะปลูก",
                    savedP5.getLegalRestrictions()
            ));

            PlantVarietyHistory h5 = new PlantVarietyHistory();
            h5.setVarietyId(savedP5.getId());
            h5.setOfficerId("VERIFIER-001");
            h5.setOfficerName("วิภา ตรวจดี");
            h5.setAction("UPDATE");
            h5.setChangedData(diffP5);
            h5.setUpdatedAt(now.minus(1, ChronoUnit.DAYS));

            historyRepository.saveAll(List.of(h4, h5));
        }

        codeGenerator.ensureAtLeast(5L);
        if (plantDirectory != null) {
            plantDirectory.reload();
        }
    }

    private long maxExistingCodeNumber() {
        long max = 0L;
        for (PlantVariety v : plantRepository.findAll()) {
            String code = v.getCode();
            if (code != null && code.startsWith("PV-")) {
                try {
                    max = Math.max(max, Long.parseLong(code.substring(3).trim()));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return max;
    }

    private PlantVariety buildPlant(
            String code,
            String name,
            String plantType,
            PlantStatus status,
            String plantId,
            String traits,
            String origin,
            String harvestPeriod,
            String diseaseResistance,
            String legalRestrictions,
            Instant createdAt,
            Instant updatedAt
    ) {
        PlantVariety p = new PlantVariety();
        p.setCode(code);
        p.setName(name);
        p.setPlantType(plantType);
        p.setStatus(status);
        p.setPlantId(plantId);
        p.setTraits(traits);
        p.setOrigin(origin);
        p.setHarvestPeriod(harvestPeriod);
        p.setDiseaseResistance(diseaseResistance);
        p.setLegalRestrictions(legalRestrictions);
        p.setPhotoUrls(List.of());
        p.setCreatedAt(createdAt);
        p.setUpdatedAt(updatedAt);
        return p;
    }
}
