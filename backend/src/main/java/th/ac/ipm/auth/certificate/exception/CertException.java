package th.ac.ipm.auth.certificate.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

public class CertException extends RuntimeException {
    private final HttpStatus status;
    private final Map<String, String> errors;

    public CertException(HttpStatus status, String message) {
        this(status, message, null);
    }

    public CertException(HttpStatus status, String message, Map<String, String> errors) {
        super(message);
        this.status = status;
        this.errors = errors;
    }

    public HttpStatus getStatus() { return status; }
    public Map<String, String> getErrors() { return errors; }
}
