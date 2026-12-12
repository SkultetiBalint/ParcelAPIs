package org.example.support;

import org.example.models.entity.Apm;
import org.example.models.entity.Client;
import org.example.models.entity.Parcel;
import org.example.models.enums.ParcelSizeCategoryEnum;
import org.example.models.enums.ParcelStatusEnum;
import org.example.models.enums.UserRoleEnum;
import org.example.security.AppUserPrincipal;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

/** Egységtesztekhez használt, determinisztikus tesztadatok. */
public final class TestFixtures {

    /** Rögzített „most”: 2026-03-02 10:00 UTC. */
    public static final Instant NOW = Instant.parse("2026-03-02T10:00:00Z");
    public static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    public static final long SENDER_ID = 1L;
    public static final long RECEIVER_ID = 2L;
    public static final long OTHER_CLIENT_ID = 3L;

    private TestFixtures() {
    }

    public static AppUserPrincipal admin() {
        return new AppUserPrincipal(100L, "admin", "x", UserRoleEnum.ADMIN, null, null, true);
    }

    public static AppUserPrincipal operator() {
        return new AppUserPrincipal(101L, "operator", "x", UserRoleEnum.OPERATOR, null, null, true);
    }

    public static AppUserPrincipal clientUser(long clientId) {
        return new AppUserPrincipal(200L + clientId, "client" + clientId, "x", UserRoleEnum.CLIENT,
                clientId, "Ügyfél " + clientId, true);
    }

    public static Client client(long id, String email) {
        Client client = new Client();
        client.setId(id);
        client.setClientName("Ügyfél " + id);
        client.setEmail(email);
        client.setAddress("Fő utca 1.");
        client.setCity("Budapest");
        client.setZipcode("1011");
        client.setPhone("+36301234567");
        return client;
    }

    public static Apm apm(long id, int capacity, int load) {
        Apm apm = new Apm();
        apm.setId(id);
        apm.setApmCode("APM-T" + id);
        apm.setName("Teszt automata " + id);
        apm.setAddress("Teszt utca " + id + ".");
        apm.setCity("Budapest");
        apm.setZipcode("1011");
        apm.setCapacity(capacity);
        apm.setCurrentLoad(load);
        apm.setActive(true);
        apm.setVersion(0L);
        return apm;
    }

    public static Parcel parcel(long id, ParcelStatusEnum status, Apm apm) {
        Parcel parcel = new Parcel();
        parcel.setId(id);
        parcel.setParcelNumber("PCL-T" + id);
        parcel.setSender(client(SENDER_ID, "sender@example.hu"));
        parcel.setReceiver(client(RECEIVER_ID, "receiver@example.hu"));
        parcel.setTargetApm(apm);
        parcel.setCurrentStatus(status);
        parcel.setWeight(new BigDecimal("1.50"));
        parcel.setSizeCategory(ParcelSizeCategoryEnum.SMALL);
        parcel.setVersion(0L);
        return parcel;
    }
}
