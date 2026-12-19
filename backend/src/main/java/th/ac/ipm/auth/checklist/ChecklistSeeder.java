package th.ac.ipm.auth.checklist;

import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.platform.DemoDataMark;

/** Example templates for local use, added only to an empty database. */
@Component
@Order(40)
@ConditionalOnProperty(name = "app.checklist.seed-demo", havingValue = "true", matchIfMissing = true)
public class ChecklistSeeder implements ApplicationRunner {
    private final ChecklistService service;
    private final DemoDataMark demo;

    public ChecklistSeeder(ChecklistService service, DemoDataMark demo) {
        this.service = service;
        this.demo = demo;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (demo.removed() || !service.templates(true).isEmpty()) return;
        service.createTemplate(new ChecklistService.TemplateInput(null, "เอกสารประกอบคำขอ (ตัวอย่าง)", "ตัวอย่างคำขอขึ้นทะเบียน",
                List.of(
                        item("เอกสารแสดงตัวตน", "สำเนาเอกสารสำหรับประกอบคำขอ", true),
                        item("รายละเอียดพันธุ์พืช", "รายละเอียดที่ใช้ประกอบคำขอ", true),
                        item("ภาพประกอบ", "ภาพสำหรับประกอบรายละเอียด", false))), "ข้อมูลสาธิต");
    }

    private static ChecklistService.ItemInput item(String name, String description, boolean required) {
        return new ChecklistService.ItemInput(null, name, description, required, true, List.of("pdf", "jpg", "jpeg", "png"), 5);
    }
}
