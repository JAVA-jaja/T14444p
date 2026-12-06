package th.ac.ipm.auth.platform;

import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns "someone else saved first" into 409 with a Thai message (the team's ApiExceptionHandler would answer 500).
 *  Only for the controllers of these two subsystems; runs before the team's handler. */
@RestControllerAdvice(basePackages = {"th.ac.ipm.auth.plantcheck", "th.ac.ipm.auth.lawrepo"})
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ConflictHandler {
    @ExceptionHandler({OptimisticLockingFailureException.class, DuplicateKeyException.class})
    public ResponseEntity<Map<String, String>> conflict(Exception exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", "ข้อมูลนี้ถูกแก้ไขโดยผู้ใช้อื่นระหว่างนั้น กรุณาโหลดหน้าใหม่แล้วลองอีกครั้ง"));
    }
}
