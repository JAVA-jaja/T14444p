package th.ac.ipm.auth.plantcheck;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import th.ac.ipm.auth.plantcheck.service.LawSections;

/** Section wording shown next to the summary must be exactly the stored law text, or nothing. */
class LawSectionsTest {
    static final String LAW = """
            พระราชบัญญัติ
            ตัวอย่าง

            มาตรา ๑ พระราชบัญญัตินี้เรียกว่า ตัวอย่าง

            มาตรา ๑๔ ห้ามมิให้ผู้ใดขาย เว้นแต่ได้รับใบอนุญาต
            บทบัญญัติมาตรานี้มิให้ใช้บังคับแก่ผู้ปลูก

            มาตรา ๑๕ ให้ผู้รวบรวมปฏิบัติตามมาตรา ๑๔

            มาตรา ๑๕ ทวิ[๓] ผู้ใดส่งออกต้องมีใบรับรอง

            มาตรา ๑๕ ฉ ผู้ส่งออกพืชควบคุมเฉพาะต้องเสียค่าตรวจ
            """;

    @Test void readsTheSectionsNamedInAReferenceTitle() {
        assertEquals(List.of("12", "14"), LawSections.cited("พระราชบัญญัติพันธุ์พืช พ.ศ. 2518 มาตรา 12 และมาตรา 14"));
        assertEquals(List.of("15", "15 ทวิ", "15 ฉ"), LawSections.cited("พ.ร.บ.กักพืช พ.ศ. 2507 มาตรา 15 มาตรา 15 ทวิ และมาตรา 15 ฉ"));
        assertEquals(List.of("33"), LawSections.cited("มาตรา ๓๓ (๔) และมาตรา 33 วรรคหนึ่ง"), "Thai digits, no duplicates, วรรค is not a suffix");
        assertEquals(List.of(), LawSections.cited("กฎกระทรวง พ.ศ. 2549"));
        assertEquals(List.of(), LawSections.cited(null));
    }

    @Test void returnsTheWholeSectionUpToTheNextBlankLine() {
        assertEquals(Optional.of("มาตรา ๑๔ ห้ามมิให้ผู้ใดขาย เว้นแต่ได้รับใบอนุญาต\nบทบัญญัติมาตรานี้มิให้ใช้บังคับแก่ผู้ปลูก"), LawSections.text(LAW, "14"));
        assertEquals(Optional.of("มาตรา ๑ พระราชบัญญัตินี้เรียกว่า ตัวอย่าง"), LawSections.text(LAW, "1"), "มาตรา ๑ is not มาตรา ๑๔");
    }

    @Test void keepsSectionsWithSuffixesApart() {
        assertEquals(Optional.of("มาตรา ๑๕ ให้ผู้รวบรวมปฏิบัติตามมาตรา ๑๔"), LawSections.text(LAW, "15"));
        assertEquals(Optional.of("มาตรา ๑๕ ทวิ[๓] ผู้ใดส่งออกต้องมีใบรับรอง"), LawSections.text(LAW, "15 ทวิ"));
        assertEquals(Optional.of("มาตรา ๑๕ ฉ ผู้ส่งออกพืชควบคุมเฉพาะต้องเสียค่าตรวจ"), LawSections.text(LAW, "15 ฉ"));
    }

    @Test void neverInventsTextThatIsNotStored() {
        assertTrue(LawSections.text(LAW, "99").isEmpty());
        assertTrue(LawSections.text(LAW, "15 ตรี").isEmpty());
        assertTrue(LawSections.text(null, "14").isEmpty());
        assertTrue(LawSections.text(LAW, "").isEmpty());
        // a mention inside another section is not a section heading
        assertTrue(LawSections.text("มาตรา ๒ ตามมาตรา ๑๔ แห่งพระราชบัญญัตินี้", "14").isEmpty());
    }

    @Test void cutsVeryLongSections() {
        String text = LawSections.text("มาตรา ๑ " + "ก".repeat(5000), "1").orElseThrow();
        assertTrue(text.length() < 4100 && text.endsWith("…"));
    }

    @Test void readsTheDefinitionsTheLawReallyGives() {
        String law = String.join("\n", "มาตรา ๒ พระราชบัญญัตินี้ให้ใช้บังคับ", "", "มาตรา ๓ ในพระราชบัญญัตินี้",
                "“พืช” หมายความว่า สิ่งมีชีวิตในอาณาจักรพืช",
                "“ส่วนขยายพันธุ์” หมายความว่า พืชหรือส่วนหนึ่งส่วนใดของพืชที่สามารถทำให้เกิดพืชต้นใหม่ได้",
                "“ขาย” หรือ “จำหน่าย” หมายความว่า จำหน่าย จ่าย แจก หรือแลกเปลี่ยน", "",
                "มาตรา ๓๓ ผู้ทรงสิทธิมีสิทธิแต่เพียงผู้เดียว ซึ่งไม่ได้นิยามไว้ในมาตรานิยาม");
        List<LawSections.Definition> defs = LawSections.definitions(law);
        assertEquals(List.of("พืช", "ส่วนขยายพันธุ์", "ขาย", "จำหน่าย"), defs.stream().map(LawSections.Definition::term).toList());
        assertEquals("พืชหรือส่วนหนึ่งส่วนใดของพืชที่สามารถทำให้เกิดพืชต้นใหม่ได้", defs.get(1).meaning());
        assertEquals("3", defs.get(1).section());
        assertEquals("จำหน่าย จ่าย แจก หรือแลกเปลี่ยน", defs.get(3).meaning(), "two terms, one meaning");
        assertTrue(defs.stream().noneMatch(d -> d.term().equals("ผู้ทรงสิทธิ")), "a word the law does not define gets nothing");
        assertEquals(List.of(), LawSections.definitions(null));
    }
}
