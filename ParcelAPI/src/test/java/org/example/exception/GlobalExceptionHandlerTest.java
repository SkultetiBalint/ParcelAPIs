package org.example.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.web.ErrorResponses;
import org.example.web.RequestIdFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

import static org.example.support.TestFixtures.CLOCK;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A hibakezelő szerződésének ellenőrzése: helyes HTTP státusz, saját hibakód,
 * magyar üzenet, requestId, és semmilyen belső részlet nem szivárog ki.
 */
class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @RestController
    static class ThrowingController {

        @GetMapping("/t/not-found")
        void notFound() {
            throw new NotFoundException(OwnStatusCodeEnum.PARCEL_NOT_FOUND, "A csomag nem található.");
        }

        @GetMapping("/t/conflict")
        void conflict() {
            throw new ConflictException(OwnStatusCodeEnum.CONFLICT, "Foglalt.");
        }

        @GetMapping("/t/rate-limited")
        void rateLimited() {
            throw new TooManyRequestsException(Duration.ofSeconds(42));
        }

        @GetMapping("/t/optimistic")
        void optimistic() {
            throw new ObjectOptimisticLockingFailureException("org.example.models.entity.Apm", 1L);
        }

        @GetMapping("/t/integrity")
        void integrity() {
            throw new DataIntegrityViolationException("duplicate key value violates unique constraint \"uk_secret\"");
        }

        @GetMapping("/t/forbidden")
        void forbidden() {
            throw new AccessDeniedException("internal reason");
        }

        @GetMapping("/t/boom")
        void boom() {
            throw new IllegalStateException("SELECT * FROM app_users -- internal detail");
        }

        @GetMapping("/t/typed/{id}")
        void typed(@PathVariable Long id) {
        }

        @GetMapping("/t/param")
        void param(@RequestParam Long clientId) {
        }

        @PostMapping("/t/body")
        void body(@Valid @RequestBody Body body) {
        }
    }

    @Data
    static class Body {
        @NotBlank(message = "A név kötelező")
        private String name;
    }

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
                .setControllerAdvice(new GlobalExceptionHandler(new ErrorResponses(mapper, CLOCK)))
                .setMessageConverters(new MappingJackson2HttpMessageConverter(mapper))
                .addFilters(new RequestIdFilter())
                .build();
    }

    @Test
    void notFound_hasUnifiedShape() throws Exception {
        mockMvc.perform(get("/t/not-found").header(RequestIdFilter.HEADER, "req-1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.httpStatusCode").value(404))
                .andExpect(jsonPath("$.ownStatusCode").value(1003))
                .andExpect(jsonPath("$.message").value("A csomag nem található."))
                .andExpect(jsonPath("$.path").value("/t/not-found"))
                .andExpect(jsonPath("$.requestId").value("req-1"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void conflict_is409() throws Exception {
        mockMvc.perform(get("/t/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.ownStatusCode").value(2005));
    }

    @Test
    void rateLimited_is429WithRetryAfter() throws Exception {
        mockMvc.perform(get("/t/rate-limited"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "42"))
                .andExpect(jsonPath("$.ownStatusCode").value(3004));
    }

    @Test
    void optimisticLock_is409ConcurrentModification() throws Exception {
        mockMvc.perform(get("/t/optimistic"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.ownStatusCode").value(2006));
    }

    @Test
    void dataIntegrity_doesNotLeakSqlDetails() throws Exception {
        mockMvc.perform(get("/t/integrity"))
                .andExpect(status().isConflict())
                .andExpect(content().string(not(containsString("uk_secret"))));
    }

    @Test
    void accessDenied_is403() throws Exception {
        mockMvc.perform(get("/t/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.ownStatusCode").value(3002))
                .andExpect(content().string(not(containsString("internal reason"))));
    }

    @Test
    void unexpectedError_is500WithoutInternals() throws Exception {
        mockMvc.perform(get("/t/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.ownStatusCode").value(9999))
                .andExpect(jsonPath("$.requestId").isNotEmpty())
                .andExpect(content().string(not(containsString("SELECT"))))
                .andExpect(content().string(not(containsString("IllegalStateException"))));
    }

    @Test
    void validationError_listsFieldsWithoutRejectedValue() throws Exception {
        mockMvc.perform(post("/t/body").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ownStatusCode").value(2001))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("A név kötelező"))
                .andExpect(jsonPath("$.fieldErrors[0].rejectedValue").doesNotExist());
    }

    @Test
    void malformedJson_is400() throws Exception {
        mockMvc.perform(post("/t/body").contentType(MediaType.APPLICATION_JSON).content("{nem json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ownStatusCode").value(2000));
    }

    @Test
    void typeMismatch_is400() throws Exception {
        mockMvc.perform(get("/t/typed/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ownStatusCode").value(2000));
    }

    @Test
    void missingParameter_is400() throws Exception {
        mockMvc.perform(get("/t/param"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("clientId")));
    }

    @Test
    void wrongMethod_is405() throws Exception {
        mockMvc.perform(put("/t/conflict"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.ownStatusCode").value(2008));
    }

    @Test
    void wrongContentType_is415() throws Exception {
        mockMvc.perform(post("/t/body").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.ownStatusCode").value(2009));
    }
}
