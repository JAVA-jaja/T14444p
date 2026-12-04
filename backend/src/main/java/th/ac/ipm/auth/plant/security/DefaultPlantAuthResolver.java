package th.ac.ipm.auth.plant.security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.plant.exception.PlantException;

/**
 * ตัวตรวจ token ของระบบทะเบียนพันธุ์พืช:
 * ปัจจุบันระบบ 1 ยังไม่ออก token ที่ระบุ role ได้
 * จึงปฏิเสธคำขอที่ไม่มี token ด้วย 401 และปฏิเสธ token ที่ยังยืนยันสิทธิ์ Verifier ไม่ได้ด้วย 403
 * โดยไม่เชื่อ role จาก client และไม่ปิดการตรวจสิทธิ์
 */
@Component
public class DefaultPlantAuthResolver implements PlantAuthResolver {

    @Override
    public PlantOfficerPrincipal requireVerifier(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new PlantException(HttpStatus.UNAUTHORIZED, "กรุณาเข้าสู่ระบบ");
        }
        String token = authorizationHeader.substring(7).trim();
        if (token.isEmpty()) {
            throw new PlantException(HttpStatus.UNAUTHORIZED, "กรุณาเข้าสู่ระบบ");
        }
        throw new PlantException(
                HttpStatus.FORBIDDEN,
                "ไม่มีสิทธิ์ดำเนินการนี้ (รอการระบุ Role จาก token ของระบบ 1)"
        );
    }
}
