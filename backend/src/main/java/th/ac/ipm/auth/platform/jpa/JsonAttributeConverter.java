package th.ac.ipm.auth.platform.jpa;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.persistence.AttributeConverter;

import java.util.function.Supplier;

/** Generic JPA AttributeConverter storing nested collections/maps as JSON TEXT across PostgreSQL and H2. */
public abstract class JsonAttributeConverter<T> implements AttributeConverter<T, String> {

    private static final ObjectMapper MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    private final TypeReference<T> typeRef;
    private final Supplier<T> emptyFactory;

    protected JsonAttributeConverter(TypeReference<T> typeRef, Supplier<T> emptyFactory) {
        this.typeRef = typeRef;
        this.emptyFactory = emptyFactory;
    }

    @Override
    public String convertToDatabaseColumn(T attribute) {
        T value = attribute != null ? attribute : emptyFactory.get();
        try {
            return MAPPER.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize JSON column", e);
        }
    }

    @Override
    public T convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return emptyFactory.get();
        }
        try {
            T parsed = MAPPER.readValue(dbData, typeRef);
            return parsed != null ? parsed : emptyFactory.get();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to deserialize JSON column", e);
        }
    }
}
