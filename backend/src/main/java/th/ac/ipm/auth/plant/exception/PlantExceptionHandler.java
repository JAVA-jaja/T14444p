package th.ac.ipm.auth.plant.exception;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import th.ac.ipm.auth.plant.controller.PlantVarietyController;
import th.ac.ipm.auth.plant.dto.PlantApiError;

@RestControllerAdvice(assignableTypes = PlantVarietyController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class PlantExceptionHandler {

    @ExceptionHandler(PlantException.class)
    public ResponseEntity<PlantApiError> handlePlantException(PlantException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(PlantApiError.of(ex.getStatus().value(), ex.getMessage(), ex.getErrors()));
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<PlantApiError> handleOptimisticLock(OptimisticLockingFailureException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(PlantApiError.of(409, "ข้อมูลถูกแก้ไขโดยผู้อื่น กรุณาโหลดใหม่", null));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<PlantApiError> handleDuplicateKey(DataIntegrityViolationException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(PlantApiError.of(409, "รหัสพันธุ์พืชนี้มีอยู่แล้ว", null));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<PlantApiError> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(PlantApiError.of(400, "ไฟล์รูปภาพไม่รองรับหรือขนาดเกินกำหนด (รองรับ JPG/PNG ไม่เกิน 5MB)", null));
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MissingServletRequestPartException.class})
    public ResponseEntity<PlantApiError> handleMissingPart(Exception ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(PlantApiError.of(400, "กรุณากรอกข้อมูลสำคัญให้ครบถ้วน", null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<PlantApiError> handleUnexpected(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(PlantApiError.of(500, "เกิดข้อผิดพลาดในระบบ กรุณาลองใหม่อีกครั้ง", null));
    }
}
