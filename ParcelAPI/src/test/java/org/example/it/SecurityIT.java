package org.example.it;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Jogosultsági mátrix (docs/03_design/api.md): minden sor egy szerepkör–végpont pár,
 * a várt HTTP státusszal. A 403-as válasz is egységes JSON hibaválasz.
 */
class SecurityIT extends AbstractIntegrationTest {

    @ParameterizedTest(name = "{0} {1} {2} -> {3}")
    @CsvSource({
            // ügyfél (CLIENT) nem fér hozzá munkatársi funkciókhoz
            "anna, GET, /clients, 403",
            "anna, GET, /dashboard/summary, 403",
            "anna, GET, /users, 403",
            "anna, GET, /audit?entityType=PARCEL&entityId=1, 403",
            "anna, GET, /notifications?clientId=1, 403",
            "anna, POST, /parcels, 403",
            "anna, PATCH, /parcels/1/status, 403",
            "anna, PATCH, /parcels/1/deliver-to-apm, 403",
            "anna, DELETE, /parcels/1, 403",
            "anna, POST, /apms, 403",
            // ügyfél saját adatai elérhetők
            "anna, GET, /parcels, 200",
            "anna, GET, /apms, 200",
            "anna, GET, /notifications/me, 200",
            "anna, GET, /auth/me, 200",
            // operátor: napi munka igen, adminisztráció nem
            "operator, GET, /clients, 200",
            "operator, GET, /dashboard/summary, 200",
            "operator, GET, /parcels, 200",
            "operator, GET, /users, 403",
            "operator, POST, /apms, 403",
            "operator, PATCH, /apms/1/active?value=false, 403",
            "operator, DELETE, /parcels/1, 403",
            "operator, DELETE, /clients/1, 403",
            "operator, GET, /parcels/1/pickup-code, 403",
            // admin
            "admin, GET, /users, 200",
            "admin, GET, /clients/stats/top-senders, 200",
            "admin, GET, /audit?entityType=PARCEL&entityId=1, 200",
            "admin, GET, /parcels/1/pickup-code, 403"
    })
    void roleMatrix(String user, HttpMethod method, String path, int expectedStatus) throws Exception {
        mockMvc.perform(as(user, request(method, API + path)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void forbiddenResponseIsUnifiedJson() throws Exception {
        getAs("anna", "/clients")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.httpStatusCode").value(403))
                .andExpect(jsonPath("$.ownStatusCode").value(3002))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void publicEndpointsNeedNoToken() throws Exception {
        mockMvc.perform(get(API + "/public/stats/active-apm-count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").isNumber());
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void unknownPathIs404ForAuthenticatedUser() throws Exception {
        getAs("admin", "/nincs-ilyen-vegpont")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.ownStatusCode").value(1000));
    }
}
