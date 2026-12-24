package com.senior.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(properties = {"outbox.polling.enabled=false", "spring.kafka.listener.auto-startup=false"})
@ActiveProfiles("prod")
class FlywayMigrationIntegrationTest {
    private static final String DATABASE_URL =
            "jdbc:h2:mem:flyway_" + UUID.randomUUID().toString().replace("-", "") + ";DB_CLOSE_DELAY=-1";

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> DATABASE_URL);
        registry.add("spring.datasource.username", () -> "sa");
        registry.add("spring.datasource.password", () -> "");
    }

    @Autowired Flyway flyway;
    @Autowired JdbcTemplate jdbc;

    @Test
    void migratesEmptyDatabaseAndPreservesDataOnRepeatedMigration() {
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("1");
        jdbc.update("insert into department (name, cost_center_code) values (?, ?)", "Migration test", "100");
        assertThat(flyway.migrate().migrationsExecuted).isZero();
        assertThat(jdbc.queryForObject("select count(*) from department where name = ?",
                Integer.class, "Migration test")).isEqualTo(1);
    }

    @Test
    void enforcesEmailUniquenessAndEmployeeReferences() {
        jdbc.update("insert into department (id, name, cost_center_code) values (1001, 'Synthetic', '100')");
        jdbc.update("insert into position (id, title, level) values (1001, 'Synthetic', 'Junior')");
        String insert = "insert into employees (name, email, department_id, position_id, created_at, status) "
                + "values (?, ?, ?, ?, current_timestamp, 'ACTIVE')";
        jdbc.update(insert, "Synthetic", "synthetic@example.test", 1001, 1001);
        assertThatThrownBy(() -> jdbc.update(insert, "Synthetic", "synthetic@example.test", 1001, 1001))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(insert, "Synthetic", "other@example.test", 999999, 1001))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(insert, "Synthetic", "other@example.test", 1001, 999999))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void refusesNonemptyUnmanagedDatabase() {
        String url = "jdbc:h2:mem:legacy_" + UUID.randomUUID().toString().replace("-", "") + ";DB_CLOSE_DELAY=-1";
        var dataSource = new org.springframework.jdbc.datasource.DriverManagerDataSource(url, "sa", "");
        new JdbcTemplate(dataSource).execute("create table legacy_data (id bigint primary key)");
        Flyway unmanaged = Flyway.configure().dataSource(dataSource).load();
        assertThatThrownBy(unmanaged::migrate).isInstanceOf(FlywayException.class)
                .hasMessageContaining("non-empty schema");
        assertThat(new JdbcTemplate(dataSource).queryForObject("select count(*) from legacy_data", Integer.class))
                .isZero();
    }
}
