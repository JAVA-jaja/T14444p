package th.ac.ipm.auth.platform.jpa;

import com.fasterxml.jackson.core.type.TypeReference;
import jakarta.persistence.Converter;

import java.util.LinkedHashMap;
import java.util.Map;

@Converter
public class ObjectMapJsonConverter extends JsonAttributeConverter<Map<String, Object>> {
    public ObjectMapJsonConverter() {
        super(new TypeReference<>() {}, LinkedHashMap::new);
    }
}
