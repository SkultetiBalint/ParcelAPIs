package org.example.it;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIT extends AbstractIntegrationTest {

    private MockHttpServletRequestBuilder loginRequest(String username, String password, String fromIp)
            throws Exception {
        return post(API + "/auth/login")
                .with(request -> {
                    request.setRemoteAddr(fromIp);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", username, "password", password)));
    }

    @Test
    void successfulLogin_returnsBearerTokenRoleAndExpiry() throws Exception {
        mockMvc.perform(loginRequest("operator", "Operator123!", "10.1.0.1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.role").value("OPERATOR"))
                .andExpect(jsonPath("$.expiresAt").isNotEmpty())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void wrongPassword_andUnknownUser_getTheSameAnswer() throws Exception {
        mockMvc.perform(loginRequest("operator", "rosszjelszo1", "10.1.0.2"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.ownStatusCode").value(3003))
                .andExpect(jsonPath("$.message").value("Hibás felhasználónév vagy jelszó"));
        mockMvc.perform(loginRequest("nemletezik", "rosszjelszo1", "10.1.0.2"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.ownStatusCode").value(3003))
                .andExpect(jsonPath("$.message").value("Hibás felhasználónév vagy jelszó"));
    }

    @Test
    void me_returnsTheLoggedInClient() throws Exception {
        getAs("anna", "/auth/me")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("anna"))
                .andExpect(jsonPath("$.role").value("CLIENT"))
                .andExpect(jsonPath("$.clientName").value("Nagy Anna"));
    }

    @Test
    void missingToken_is401Json() throws Exception {
        mockMvc.perform(get(API + "/parcels"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.ownStatusCode").value(3001))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void invalidToken_is401() throws Exception {
        mockMvc.perform(get(API + "/parcels").header(HttpHeaders.AUTHORIZATION, "Bearer nem.ervenyes.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.ownStatusCode").value(3001));
    }

    @Test
    void validationErrorOnLogin_is400() throws Exception {
        mockMvc.perform(loginRequest("", "", "10.1.0.3"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ownStatusCode").value(2001));
    }

    @Test
    void tooManyAttempts_is429WithRetryAfter() throws Exception {
        String ip = "10.1.0.99";
        // a teszt profilban 5 kísérlet / perc a korlát
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(loginRequest("operator", "rosszjelszo1", ip)).andExpect(status().isUnauthorized());
        }
        mockMvc.perform(loginRequest("operator", "Operator123!", ip))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.ownStatusCode").value(3004));
        // más IP-címről továbbra is be lehet jelentkezni
        mockMvc.perform(loginRequest("operator", "Operator123!", "10.1.0.100")).andExpect(status().isOk());
    }

    @Test
    void disabledUserCannotLogIn_andExistingTokenStopsWorking() throws Exception {
        String username = unique("it.user.").toLowerCase();
        String body = mockMvc.perform(as("admin", post(API + "/users"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "password", "Operator9876", "role", "OPERATOR"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long userId = objectMapper.readTree(body).get("id").asLong();
        String token = login(username, "Operator9876");

        mockMvc.perform(as("admin", patch(API + "/users/" + userId + "/enabled")).param("value", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(get(API + "/parcels").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(loginRequest(username, "Operator9876", "10.1.0.4"))
                .andExpect(status().isUnauthorized());
    }
}
