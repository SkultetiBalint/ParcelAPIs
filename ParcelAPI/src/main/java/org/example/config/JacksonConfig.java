package org.example.config;

import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Időbélyegek egyértelmű formátuma az API-ban.
 *
 * <p>Az alkalmazás minden időpontot UTC-ben tárol és kezel ({@link ClockConfig}). A
 * {@link LocalDateTime} mezők ezért „Z” (UTC) jelöléssel kerülnek a JSON-ba
 * (pl. {@code 2026-03-02T10:15:30.000Z}), így a böngésző helyesen váltja át helyi időre.</p>
 */
@Configuration
public class JacksonConfig {

    private static final DateTimeFormatter UTC_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer utcLocalDateTimeCustomizer() {
        return builder -> builder.serializerByType(LocalDateTime.class, new LocalDateTimeSerializer(UTC_FORMAT));
    }
}
