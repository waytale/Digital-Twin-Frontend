package hu.digital_twin.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

@Converter(autoApply = true)
public class LocalDateTimeAttributeConverter
        implements AttributeConverter<LocalDateTime, String> {
    private static final Pattern EPOCH_MILLIS = Pattern.compile("\\d{13}");
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    @Override
    public String convertToDatabaseColumn(LocalDateTime value) {
        return value == null ? null : value.format(FORMATTER);
    }

    @Override
    public LocalDateTime convertToEntityAttribute(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String normalized = value.trim();
        if (EPOCH_MILLIS.matcher(normalized).matches()) {
            return Instant.ofEpochMilli(Long.parseLong(normalized))
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime();
        }

        return LocalDateTime.parse(normalized.replace(' ', 'T'));
    }
}
