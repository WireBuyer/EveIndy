package com.wirebuyer.eveindy_backend;

import com.wirebuyer.eveindy_backend.industry.SdeDataSourceConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import javax.sql.DataSource;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

@Testcontainers
@SpringBootTest(
        classes = DatabaseConnectionTests.DatabaseTestConfiguration.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.datasource.hikari.connection-timeout=5000"
        })
@ActiveProfiles("test")
class DatabaseConnectionTests {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private DataSource postgres;

    @Autowired
    @Qualifier("sde")
    private DataSource sqlite;

    @Test
    void defaultDataSourceWritesToPostgres() throws SQLException {
        String marker = "test-marker";
        try (var connection = postgres.getConnection()) {
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("PostgreSQL");
            connection.setAutoCommit(false);
            try {
                try (var statement = connection.createStatement()) {
                    statement.executeUpdate("""
                            CREATE TEMPORARY TABLE database_routing_probe (
                                marker VARCHAR(36)
                            ) ON COMMIT DROP
                            """);
                }
                try (var insert = connection.prepareStatement(
                        "INSERT INTO database_routing_probe (marker) VALUES (?)")) {
                    insert.setString(1, marker);
                    assertThat(insert.executeUpdate()).isEqualTo(1);
                }
                try (var statement = connection.createStatement();
                     var rows = statement.executeQuery("SELECT marker FROM database_routing_probe")) {
                    assertThat(rows.next()).isTrue();
                    assertThat(rows.getString("marker")).isEqualTo(marker);
                }
            } finally {
                connection.rollback();
            }
        }
    }

    @Test
    void sqliteReadsTheExistingEveReferenceData() throws SQLException {
        try (var connection = sqlite.getConnection();
             var statement = connection.createStatement();
             var rows = statement.executeQuery("SELECT typeID FROM invTypes LIMIT 1")) {
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("SQLite");
            assertThat(rows.next()).isTrue();
        }
    }

    @Test
    void sqliteRejectsWrites() throws SQLException {
        try (var connection = sqlite.getConnection()) {
            connection.setAutoCommit(false);
            try (var statement = connection.createStatement()) {
                assertThatExceptionOfType(SQLException.class)
                        .isThrownBy(() -> statement.executeUpdate(
                                "CREATE TABLE database_routing_probe (marker TEXT)"))
                        .withMessageContaining("SQLITE_READONLY");
            } finally {
                connection.rollback();
            }
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ImportAutoConfiguration(DataSourceAutoConfiguration.class)
    @Import(SdeDataSourceConfig.class)
    static class DatabaseTestConfiguration {
    }
}
