package th.ac.ipm.auth.platform.jpa;

import com.fasterxml.jackson.core.type.TypeReference;
import jakarta.persistence.Converter;

import java.util.ArrayList;
import java.util.List;

@Converter
public class StringListJsonConverter extends JsonAttributeConverter<List<String>> {
    public StringListJsonConverter() {
        super(new TypeReference<>() {}, ArrayList::new);
    }
}
