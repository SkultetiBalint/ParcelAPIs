package org.example.it;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A teljes csomag-életciklus valódi adatbázissal: rögzítés → úton → telephelyen →
 * automatában → átvétel, a kapcsolódó nyomkövetési, értesítési és audit adatokkal.
 */
class ParcelLifecycleIT extends AbstractIntegrationTest {

    private static final String ANNA = "anna.nagy@example.hu";
    private static final String BELA = "bela.kovacs@example.hu";

    private void changeStatus(long parcelId, String status) throws Exception {
        mockMvc.perform(as("operator", patch(API + "/parcels/" + parcelId + "/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", status))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStatus").value(status));
    }

    @Test
    void happyPath_fromRegistrationToPickupByReceiver() throws Exception {
        long apm = createApm(5);
        long parcelId = createParcel(BELA, ANNA, apm);

        changeStatus(parcelId, "IN_TRANSIT");
        changeStatus(parcelId, "AT_DEPOT");
        deliver(parcelId, apm);
        assertThat(apmLoad(apm)).isEqualTo(1);

        // a címzett látja a kódot, a lista nem tartalmazza
        getAs("anna", "/parcels/" + parcelId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStatus").value("READY_FOR_PICKUP"))
                .andExpect(jsonPath("$.pickupCode").doesNotExist())
                .andExpect(jsonPath("$.pickupDeadline").isNotEmpty());
        JsonNode code = body(getAs("anna", "/parcels/" + parcelId + "/pickup-code").andExpect(status().isOk()));
        assertThat(code.get("pickupCode").asText()).hasSize(8).isEqualTo(pickupCodeFromDb(parcelId));

        // átvétel kisbetűs kóddal
        mockMvc.perform(as("anna", patch(API + "/parcels/" + parcelId + "/pickup"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("pickupCode", code.get("pickupCode").asText().toLowerCase()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStatus").value("PICKED_UP"))
                .andExpect(jsonPath("$.pickedUpAt").isNotEmpty());
        assertThat(apmLoad(apm)).isZero();

        // nyomkövetés időrendben, a végrehajtó felhasználó nevével
        JsonNode trackings = body(getAs("anna", "/parcels/" + parcelId + "/trackings?sort=asc")
                .andExpect(status().isOk()));
        assertThat(trackings).extracting(t -> t.get("eventType").asText())
                .containsExactly("PARCEL_CREATED", "IN_TRANSIT", "AT_DEPOT", "READY_FOR_PICKUP", "PICKED_UP");
        assertThat(trackings.get(0).get("createdBy").asText()).isEqualTo("operator");
        assertThat(trackings.get(4).get("createdBy").asText()).isEqualTo("anna");

        JsonNode descending = body(getAs("anna", "/parcels/" + parcelId + "/trackings?sort=desc"));
        assertThat(descending.get(0).get("eventType").asText()).isEqualTo("PICKED_UP");

        // audit: minden lépés naplózva
        JsonNode audit = body(getAs("operator", "/parcels/" + parcelId + "/audit").andExpect(status().isOk()));
        assertThat(audit).extracting(a -> a.get("action").asText())
                .contains("CREATE", "STATUS_CHANGE", "DELIVER_TO_APM", "PICKUP");

        // a címzett értesítést kapott az átvehetőségről, a feladó az átvételről
        JsonNode annaNotifications = body(getAs("anna", "/notifications/me"));
        assertThat(annaNotifications).anySatisfy(n -> {
            assertThat(n.get("parcelId").asLong()).isEqualTo(parcelId);
            assertThat(n.get("type").asText()).isEqualTo("PARCEL_READY_FOR_PICKUP");
        });
        JsonNode belaNotifications = body(getAs("bela", "/notifications/me"));
        assertThat(belaNotifications).anySatisfy(n -> {
            assertThat(n.get("parcelId").asLong()).isEqualTo(parcelId);
            assertThat(n.get("type").asText()).isEqualTo("PICKUP_CONFIRMED");
        });
    }

    @Test
    void wrongPickupCode_isRejectedAndNothingChanges() throws Exception {
        long apm = createApm(5);
        long parcelId = createParcel(BELA, ANNA, apm);
        deliver(parcelId, apm);

        mockMvc.perform(as("anna", patch(API + "/parcels/" + parcelId + "/pickup"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("pickupCode", "ZZZZ9999"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ownStatusCode").value(2004));

        getAs("operator", "/parcels/" + parcelId).andExpect(jsonPath("$.currentStatus").value("READY_FOR_PICKUP"));
        assertThat(apmLoad(apm)).isEqualTo(1);
    }

    @Test
    void invalidTransitions_areRejectedWith2002() throws Exception {
        long apm = createApm(5);
        long parcelId = createParcel(BELA, ANNA, apm);
        changeStatus(parcelId, "AT_DEPOT");

        // visszafelé nem lehet
        mockMvc.perform(as("operator", patch(API + "/parcels/" + parcelId + "/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "IN_TRANSIT"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ownStatusCode").value(2002));
        // ezen a végponton csak szállítási állapot rögzíthető
        mockMvc.perform(as("operator", patch(API + "/parcels/" + parcelId + "/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "PICKED_UP"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ownStatusCode").value(2002));
        // nem lejárt csomag nem küldhető vissza
        mockMvc.perform(as("operator", patch(API + "/parcels/" + parcelId + "/return")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ownStatusCode").value(2002));
    }

    @Test
    void updateAndDelete_onlyBeforeProcessing() throws Exception {
        long apm = createApm(5);
        long parcelId = createParcel(BELA, ANNA, apm);

        mockMvc.perform(as("operator", put(API + "/parcels/" + parcelId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("weight", "3.75", "sizeCategory", "MEDIUM"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weight").value(3.75))
                .andExpect(jsonPath("$.sizeCategory").value("MEDIUM"));

        changeStatus(parcelId, "IN_TRANSIT");
        mockMvc.perform(as("admin", delete(API + "/parcels/" + parcelId)))
                .andExpect(status().isBadRequest());

        long second = createParcel(BELA, ANNA, apm);
        mockMvc.perform(as("admin", delete(API + "/parcels/" + second))).andExpect(status().isNoContent());
        getAs("admin", "/parcels/" + second).andExpect(status().isNotFound());
    }

    @Test
    void createValidation_reportsFieldErrors() throws Exception {
        mockMvc.perform(as("operator", post(API + "/parcels"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("parcelNumber", "rossz", "senderEmail", "nem-email",
                                "receiverEmail", ANNA, "targetApmId", 1, "weight", "75", "sizeCategory", "SMALL"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ownStatusCode").value(2001))
                .andExpect(jsonPath("$.fieldErrors[?(@.field == 'parcelNumber')]").exists())
                .andExpect(jsonPath("$.fieldErrors[?(@.field == 'senderEmail')]").exists())
                .andExpect(jsonPath("$.fieldErrors[?(@.field == 'weight')]").exists());
    }

    @Test
    void duplicateParcelNumber_is409() throws Exception {
        String number = unique("PCL-DUP");
        Map<String, Object> request = Map.of("parcelNumber", number, "senderEmail", BELA, "receiverEmail", ANNA,
                "targetApmId", apmId("APM-BP01"), "weight", "1.00", "sizeCategory", "SMALL");
        mockMvc.perform(as("operator", post(API + "/parcels"))
                        .contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isCreated());
        mockMvc.perform(as("operator", post(API + "/parcels"))
                        .contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.ownStatusCode").value(2005));
    }
}
