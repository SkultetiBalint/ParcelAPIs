package org.example.it;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Automata-kapacitás és -állapot szabályai. */
class CapacityIT extends AbstractIntegrationTest {

    private static final String BELA = "bela.kovacs@example.hu";
    private static final String ANNA = "anna.nagy@example.hu";

    @Test
    void fullApmRejectsDelivery() throws Exception {
        long apm = createApm(1);
        long first = createParcel(BELA, ANNA, apm);
        long second = createParcel(BELA, ANNA, apm);
        deliver(first, apm);

        mockMvc.perform(as("operator", patch(API + "/parcels/" + second + "/deliver-to-apm"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("apmId", apm))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ownStatusCode").value(2003));

        assertThat(apmLoad(apm)).isEqualTo(1);
        getAs("operator", "/parcels/" + second).andExpect(jsonPath("$.currentStatus").value("REGISTERED"));
    }

    @Test
    void apmWithParcelsCannotBeDeactivated_emptyOneCan() throws Exception {
        long apm = createApm(2);
        long parcel = createParcel(BELA, ANNA, apm);
        deliver(parcel, apm);

        mockMvc.perform(as("admin", patch(API + "/apms/" + apm + "/active")).param("value", "false"))
                .andExpect(status().isBadRequest());

        long empty = createApm(2);
        mockMvc.perform(as("admin", patch(API + "/apms/" + empty + "/active")).param("value", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void inactiveApmCannotBeTargeted() throws Exception {
        long inactive = apmId("APM-VES01");

        mockMvc.perform(as("operator", post(API + "/parcels"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("parcelNumber", unique("PCL-IN"), "senderEmail", BELA,
                                "receiverEmail", ANNA, "targetApmId", inactive, "weight", "1.00",
                                "sizeCategory", "SMALL"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.ownStatusCode").value(1005));
    }
}
