package th.ac.ipm.auth.certificate.exception;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import th.ac.ipm.auth.certificate.controller.CertificateController;
import th.ac.ipm.auth.certificate.controller.FileDownloadController;
import th.ac.ipm.auth.certificate.dto.CertApiError;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice(assignableTypes = {CertificateController.class, FileDownloadController.class})
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CertExceptionHandler {

    @ExceptionHandler(CertException.class)
    public ResponseEntity<CertApiError> handleCertException(CertException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(CertApiError.of(ex.getStatus().value(), ex.getMessage(), ex.getErrors()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<CertApiError> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            errors.put(fe.getField(), fe.getDefaultMessage());
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(CertApiError.of(400, "กรุณากรอกข้อมูลสำคัญให้ครบถ้วน", errors));
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<CertApiError> handleOptimisticLock(OptimisticLockingFailureException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(CertApiError.of(409, "ข้อมูลถูกแก้ไขโดยผู้อื่น กรุณาโหลดใหม่", null));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<CertApiError> handleDuplicateKey(DataIntegrityViolationException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(CertApiError.of(409, "ใบรับรองนี้มีคำร้องต่ออายุที่รอพิจารณาแล้ว", null));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<CertApiError> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(CertApiError.of(400, "ไฟล์เอกสารแนบไม่ถูกต้อง กรุณาอัปโหลดไฟล์ PDF หรือ JPG/PNG ขนาดไม่เกิน 10MB", null));
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MissingServletRequestPartException.class})
    public ResponseEntity<CertApiError> handleMissingPart(Exception ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(CertApiError.of(400, "กรุณาระบุเหตุผลและแนบหลักฐานประกอบให้ครบถ้วน", null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<CertApiError> handleUnexpected(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(CertApiError.of(500, "เกิดข้อผิดพลาดในระบบ กรุณาลองใหม่อีกครั้ง", null));
    }
}
