package com.avee.baskt;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SchemaMigrationTest extends AbstractIntegrationTest {

    @Test
    void postgisIsInstalled() {
        String version = jdbc.queryForObject("SELECT PostGIS_Version()", String.class);
        assertThat(version).isNotBlank();
    }

    @Test
    void coreTablesExist() {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM information_schema.tables "
                        + "WHERE table_name IN ('users','stores','products','store_products')",
                Integer.class);
        assertThat(count).isEqualTo(4);
    }
}