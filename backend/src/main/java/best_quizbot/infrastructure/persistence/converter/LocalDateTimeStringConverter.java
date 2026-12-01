package best_quizbot.infrastructure.persistence.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.time.LocalDateTime;

/**
 * Конвертер между LocalDateTime и String (ISO-8601) для хранения в SQLite.
 */
@Converter
public class LocalDateTimeStringConverter implements AttributeConverter<LocalDateTime, String> {

    /**
     * Конвертирует LocalDateTime в String (ISO-8601) для хранения в базе данных.
     *
     * @param attribute LocalDateTime для конвертации
     * @return String (ISO-8601) или null, если attribute == null
     */
    @Override
    public String convertToDatabaseColumn(LocalDateTime attribute) {
        return attribute == null ? null : attribute.toString();
    }

    /**
     * Конвертирует String (ISO-8601) в LocalDateTime для использования в коде.
     *
     * @param dbData String (ISO-8601) для конвертации
     * @return LocalDateTime или null, если dbData == null
     */
    @Override
    public LocalDateTime convertToEntityAttribute(String dbData) {
        return dbData == null ? null : LocalDateTime.parse(dbData);
    }
}
