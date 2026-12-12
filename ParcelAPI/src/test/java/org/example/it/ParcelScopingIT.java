package org.example.it;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Adathozzáférés-szűkítés: az ügyfél csak a saját (feladott vagy neki címzett)
 * csomagjait és értesítéseit látja; idegen rekordra 404 a válasz, így annak
 * létezése sem derül ki.
 */
class ParcelScopingIT extends AbstractIntegrationTest {

    private static final String ANNA = "anna.nagy@example.hu";
    private static final String CSILLA = "csilla.szabo@example.hu";
    private static final String DAVID = "david.toth@example.hu";

    @Test
    void clientListContainsOnlyOwnParcels() throws Exception {
        long apm = createApm(5);
        long annasParcel = createParcel(CSILLA, ANNA, apm);
        long foreignParcel = createParcel(CSILLA, DAVID, apm);

        JsonNode list = body(getAs("anna", "/parcels").andExpect(status().isOk()));

        assertThat(list).extracting(p -> p.get("id").asLong()).contains(annasParcel).doesNotContain(foreignParcel);
        assertThat(list).allSatisfy(p -> assertThat(
                ANNA.equals(p.get("senderEmail").asText()) || ANNA.equals(p.get("receiverEmail").asText())).isTrue());
    }

    @Test
    void foreignParcelIs404_forEveryReadEndpoint() throws Exception {
        long apm = createApm(5);
        long foreign = createParcel(CSILLA, DAVID, apm);
        deliver(foreign, apm);

        getAs("anna", "/parcels/" + foreign).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.ownStatusCode").value(1003));
        getAs("anna", "/parcels/" + foreign + "/trackings").andExpect(status().isNotFound());
        getAs("anna", "/parcels/" + foreign + "/pickup-code").andExpect(status().isNotFound());
    }

    @Test
    void foreignClientCannotPickUp_evenWithTheRightCode() throws Exception {
        long apm = createApm(5);
        long foreign = createParcel(CSILLA, DAVID, apm);
        deliver(foreign, apm);

        mockMvc.perform(as("anna", patch(API + "/parcels/" + foreign + "/pickup"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("pickupCode", pickupCodeFromDb(foreign)))))
                .andExpect(status().isNotFound());
        getAs("operator", "/parcels/" + foreign).andExpect(jsonPath("$.currentStatus").value("READY_FOR_PICKUP"));
    }

    @Test
    void senderSeesParcelButNotThePickupCode() throws Exception {
        long apm = createApm(5);
        long parcel = createParcel(ANNA, CSILLA, apm);
        deliver(parcel, apm);

        getAs("anna", "/parcels/" + parcel).andExpect(status().isOk());
        getAs("anna", "/parcels/" + parcel + "/pickup-code").andExpect(status().isNotFound());
    }

    @Test
    void clientCannotMarkForeignNotificationAsRead() throws Exception {
        long apm = createApm(5);
        long parcel = createParcel(ANNA, DAVID, apm);
        Long davidsNotification = jdbcTemplate.queryForObject(
                "SELECT n.id FROM notifications n JOIN clients c ON c.id = n.client_id "
                        + "WHERE n.parcel_id = ? AND c.email = ? ORDER BY n.id LIMIT 1",
                Long.class, parcel, DAVID);

        mockMvc.perform(as("anna", patch(API + "/notifications/" + davidsNotification + "/read")))
                .andExpect(status().isNotFound());
        Boolean read = jdbcTemplate.queryForObject("SELECT is_read FROM notifications WHERE id = ?", Boolean.class,
                davidsNotification);
        assertThat(read).isFalse();
    }

    @Test
    void myNotificationsContainsOnlyOwn() throws Exception {
        Long annaClientId = jdbcTemplate.queryForObject("SELECT id FROM clients WHERE email = ?", Long.class, ANNA);

        JsonNode notifications = body(getAs("anna", "/notifications/me").andExpect(status().isOk()));

        assertThat(notifications).allSatisfy(n -> assertThat(n.get("clientId").asLong()).isEqualTo(annaClientId));
    }
}
