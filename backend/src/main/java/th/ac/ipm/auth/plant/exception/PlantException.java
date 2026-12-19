package th.ac.ipm.auth.plant.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

public class PlantException extends RuntimeException {
    private final HttpStatus status;
    private final Map<String, String> errors;

    public PlantException(HttpStatus status, String message) {
        this(status, message, null);
    }

    public PlantException(HttpStatus status, String message, Map<String, String> errors) {
        super(message);
        this.status = status;
        this.errors = errors;
    }

    public HttpStatus getStatus() { return status; }
    public Map<String, String> getErrors() { return errors; }
}
