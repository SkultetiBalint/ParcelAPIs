package org.example.it;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API-szerződés teszt: a generált OpenAPI leírás tartalmazza a dokumentált
 * végpontokat (docs/03_design/api.md), és a hibaválasz szerkezete stabil.
 */
class ContractIT extends AbstractIntegrationTest {

    private static final List<String> DOCUMENTED_PATHS = List.of(
            "/api/v1/auth/login",
            "/api/v1/auth/me",
            "/api/v1/users",
            "/api/v1/users/{id}/enabled",
            "/api/v1/clients",
            "/api/v1/clients/page",
            "/api/v1/clients/{id}",
            "/api/v1/clients/stats/top-senders",
            "/api/v1/clients/stats/inactive-last-month",
            "/api/v1/apms",
            "/api/v1/apms/{id}/active",
            "/api/v1/parcels",
            "/api/v1/parcels/{id}",
            "/api/v1/parcels/{id}/status",
            "/api/v1/parcels/{id}/deliver-to-apm",
            "/api/v1/parcels/{id}/pickup",
            "/api/v1/parcels/{id}/return",
            "/api/v1/parcels/{id}/pickup-code",
            "/api/v1/parcels/{id}/trackings",
            "/api/v1/parcels/{id}/audit",
            "/api/v1/notifications",
            "/api/v1/notifications/me",
            "/api/v1/notifications/{id}/read",
            "/api/v1/dashboard/summary",
            "/api/v1/audit",
            "/api/v1/public/stats/active-apm-count");

    @Test
    void openApiDescribesEveryDocumentedEndpoint_andNothingElse() throws Exception {
        JsonNode spec = body(mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk()));

        List<String> actual = iterate(spec.get("paths"));
        assertThat(actual).containsExactlyInAnyOrderElementsOf(DOCUMENTED_PATHS);
        assertThat(spec.at("/components/securitySchemes/bearerAuth/scheme").asText()).isEqualTo("bearer");
    }

    @Test
    void errorResponseHasStableShape() throws Exception {
        JsonNode error = body(getAs("admin", "/parcels/999999999").andExpect(status().isNotFound()));

        assertThat(iterate(error)).containsExactlyInAnyOrder(
                "httpStatusCode", "ownStatusCode", "message", "timestamp", "path", "requestId");
    }

    private static List<String> iterate(JsonNode object) {
        List<String> names = new ArrayList<>();
        object.fieldNames().forEachRemaining(names::add);
        return names;
    }
}
