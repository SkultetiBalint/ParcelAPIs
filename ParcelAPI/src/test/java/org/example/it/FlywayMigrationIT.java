package org.example.it;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Az adatbázisséma kizárólag Flyway migrációkból jön létre, és a JPA leképezés
 * ({@code ddl-auto=validate}) illeszkedik hozzá – különben a kontextus el sem indulna.
 */
class FlywayMigrationIT extends AbstractIntegrationTest {

    @Autowired private Flyway flyway;

    @Test
    void allMigrationsApplied_noneOutstanding() {
        MigrationInfo[] applied = flyway.info().applied();

        assertThat(Arrays.stream(applied).map(m -> m.getVersion().getVersion()))
                .contains("1", "1000");
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(Arrays.stream(applied)).allSatisfy(m -> assertThat(m.getState().isFailed()).isFalse());
    }

    @Test
    void databaseConstraintsProtectInvariants() {
        // a kapacitásnál nagyobb terhelés adatbázis-szinten is tiltott
        assertThatThrownBy(() -> jdbcTemplate.update(
                        "UPDATE apms SET current_load = capacity + 1 WHERE apm_code = 'APM-BP01'"))
                .isInstanceOf(DataIntegrityViolationException.class);
        // ügyfél fiókhoz kötelező az ügyfél
        assertThatThrownBy(() -> jdbcTemplate.update(
                        "INSERT INTO app_users (username, password_hash, role) VALUES ('x-client', 'h', 'CLIENT')"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void seedDataIsConsistent_apmLoadEqualsReadyParcels() {
        Integer mismatches = jdbcTemplate.queryForObject("""
                SELECT count(*) FROM apms a
                WHERE a.apm_code NOT LIKE 'APM-IT%'
                  AND a.current_load <> (SELECT count(*) FROM parcels p
                                         WHERE p.target_apm_id = a.id
                                           AND p.current_status = 'READY_FOR_PICKUP' AND NOT p.deleted)
                """, Integer.class);
        assertThat(mismatches).isZero();
    }
}
