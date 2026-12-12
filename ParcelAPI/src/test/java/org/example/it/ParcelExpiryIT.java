package org.example.it;

import com.fasterxml.jackson.databind.JsonNode;
import org.example.service.ParcelExpiryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Lejárat és visszaküldés: a határidő a tesztben az adatbázisban kerül a múltba,
 * az ütemezett feladat helyett a tesztek közvetlenül hívják a szolgáltatást.
 */
class ParcelExpiryIT extends AbstractIntegrationTest {

    private static final String BELA = "bela.kovacs@example.hu";
    private static final String ANNA = "anna.nagy@example.hu";

    @Autowired private ParcelExpiryService parcelExpiryService;

    private void moveDeadlineToPast(long parcelId) {
        jdbcTemplate.update("UPDATE parcels SET pickup_deadline = delivered_to_apm_at - INTERVAL '1 hour' WHERE id = ?", parcelId);
    }

    @Test
    void scheduledExpiry_releasesSlot_andParcelCanBeReturned() throws Exception {
        long apm = createApm(3);
        long parcelId = createParcel(BELA, ANNA, apm);
        deliver(parcelId, apm);
        moveDeadlineToPast(parcelId);

        int expired = parcelExpiryService.expireOverdueParcels();

        assertThat(expired).isGreaterThanOrEqualTo(1);
        getAs("operator", "/parcels/" + parcelId).andExpect(jsonPath("$.currentStatus").value("EXPIRED"));
        assertThat(apmLoad(apm)).isZero();

        JsonNode trackings = body(getAs("operator", "/parcels/" + parcelId + "/trackings?sort=desc"));
        assertThat(trackings.get(0).get("eventType").asText()).isEqualTo("EXPIRED");
        assertThat(trackings.get(0).get("createdBy").asText()).isEqualTo("system");

        mockMvc.perform(as("operator", patch(API + "/parcels/" + parcelId + "/return")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStatus").value("RETURNED"));
        JsonNode senderNotifications = body(getAs("bela", "/notifications/me"));
        assertThat(senderNotifications).anySatisfy(n -> {
            assertThat(n.get("parcelId").asLong()).isEqualTo(parcelId);
            assertThat(n.get("type").asText()).isEqualTo("PARCEL_RETURNED");
        });
    }

    @Test
    void pickupAfterDeadline_isRejected_andExpiryIsPersisted() throws Exception {
        long apm = createApm(3);
        long parcelId = createParcel(BELA, ANNA, apm);
        deliver(parcelId, apm);
        String code = pickupCodeFromDb(parcelId);
        moveDeadlineToPast(parcelId);

        mockMvc.perform(as("anna", patch(API + "/parcels/" + parcelId + "/pickup"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("pickupCode", code))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ownStatusCode").value(2007));

        // a lejárat a hibás kérés ellenére (külön tranzakcióban) mentődött
        getAs("operator", "/parcels/" + parcelId).andExpect(jsonPath("$.currentStatus").value("EXPIRED"));
        assertThat(apmLoad(apm)).isZero();
    }
}
