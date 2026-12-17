package th.ac.ipm.auth.plant.model;

import com.fasterxml.jackson.core.type.TypeReference;
import jakarta.persistence.Converter;
import th.ac.ipm.auth.platform.jpa.JsonAttributeConverter;

import java.util.LinkedHashMap;
import java.util.Map;

@Converter
public class FieldChangeMapJsonConverter extends JsonAttributeConverter<Map<String, FieldChange>> {
    public FieldChangeMapJsonConverter() {
        super(new TypeReference<>() {}, LinkedHashMap::new);
    }
}
