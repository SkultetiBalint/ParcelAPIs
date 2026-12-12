package org.example.it;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integrációs tesztek közös alapja: teljes Spring kontextus, valódi PostgreSQL
 * (Testcontainers), Flyway migráció + demó adatok, MockMvc a teljes szűrőlánccal
 * (JWT, jogosultság, hibakezelés).
 *
 * <p>Ha a {@code TEST_DB_URL} környezeti változó meg van adva (pl. CI service konténer
 * vagy helyi PostgreSQL), konténer helyett azt az adatbázist használja.</p>
 *
 * <p>A tesztek közös adatbázison futnak, ezért minden teszt saját, egyedi adatot hoz
 * létre, a demó adatokat pedig csak olvassa.</p>
 */
@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    protected static final String API = "/api/v1";

    private static final String EXTERNAL_DB_URL = System.getenv("TEST_DB_URL");
    private static final PostgreSQLContainer<?> POSTGRES;
    private static final Map<String, String> TOKENS = new ConcurrentHashMap<>();

    static {
        if (EXTERNAL_DB_URL == null || EXTERNAL_DB_URL.isBlank()) {
            POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
            POSTGRES.start();
        } else {
            POSTGRES = null;
        }
    }

    @Autowired protected MockMvc mockMvc;
    @Autowired protected ObjectMapper objectMapper;
    @Autowired protected JdbcTemplate jdbcTemplate;

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        if (POSTGRES != null) {
            registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
            registry.add("spring.datasource.username", POSTGRES::getUsername);
            registry.add("spring.datasource.password", POSTGRES::getPassword);
        } else {
            registry.add("spring.datasource.url", () -> EXTERNAL_DB_URL);
            registry.add("spring.datasource.username", () -> envOr("TEST_DB_USER", "postgres"));
            registry.add("spring.datasource.password", () -> envOr("TEST_DB_PASSWORD", ""));
        }
    }

    private static String envOr(String name, String fallback) {
        String value = System.getenv(name);
        return value == null ? fallback : value;
    }

    // ---- Hitelesítés --------------------------------------------------------------

    /** A demó adatok jelszavai (csak dev/test profil, éles környezetben nincsenek). */
    protected static String demoPassword(String username) {
        return switch (username) {
            case "admin" -> "Admin123!";
            case "operator" -> "Operator123!";
            default -> "Client123!";
        };
    }

    protected String token(String username) {
        return TOKENS.computeIfAbsent(username, u -> login(u, demoPassword(u)));
    }

    protected String login(String username, String password) {
        try {
            String body = mockMvc.perform(post(API + "/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("username", username, "password", password))))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            return objectMapper.readTree(body).get("token").asText();
        } catch (Exception e) {
            throw new IllegalStateException("Bejelentkezés sikertelen: " + username, e);
        }
    }

    protected MockHttpServletRequestBuilder as(String username, MockHttpServletRequestBuilder request) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token(username));
    }

    // ---- JSON segédfüggvények ---------------------------------------------------------

    protected String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    protected JsonNode body(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString());
    }

    // ---- Tesztadat-építők ---------------------------------------------------------------

    protected static String unique(String prefix) {
        return prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
    }

    protected long apmId(String apmCode) {
        Long id = jdbcTemplate.queryForObject("SELECT id FROM apms WHERE apm_code = ?", Long.class, apmCode);
        return id == null ? -1 : id;
    }

    protected int apmLoad(long apmId) {
        Integer load = jdbcTemplate.queryForObject("SELECT current_load FROM apms WHERE id = ?", Integer.class, apmId);
        return load == null ? -1 : load;
    }

    protected long createApm(int capacity) throws Exception {
        JsonNode apm = body(mockMvc.perform(as("admin", post(API + "/apms"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("apmCode", unique("APM-IT"), "name", "Teszt automata",
                                "address", "Teszt utca 1.", "zipcode", "1011", "city", "Budapest",
                                "capacity", capacity))))
                .andExpect(status().isCreated()));
        return apm.get("id").asLong();
    }

    protected long createParcel(String senderEmail, String receiverEmail, long apmId) throws Exception {
        JsonNode parcel = body(mockMvc.perform(as("operator", post(API + "/parcels"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("parcelNumber", unique("PCL-IT"), "senderEmail", senderEmail,
                                "receiverEmail", receiverEmail, "targetApmId", apmId,
                                "weight", "1.25", "sizeCategory", "SMALL"))))
                .andExpect(status().isCreated()));
        return parcel.get("id").asLong();
    }

    protected void deliver(long parcelId, long apmId) throws Exception {
        mockMvc.perform(as("operator", patch(API + "/parcels/" + parcelId + "/deliver-to-apm"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("apmId", apmId))))
                .andExpect(status().isOk());
    }

    protected String pickupCodeFromDb(long parcelId) {
        return jdbcTemplate.queryForObject("SELECT pickup_code FROM parcels WHERE id = ?", String.class, parcelId);
    }

    protected ResultActions getAs(String username, String path) throws Exception {
        return mockMvc.perform(as(username, get(API + path)));
    }
}
