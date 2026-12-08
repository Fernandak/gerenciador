package com.devinspira.cliente;

import com.devinspira.cliente.model.Cliente;
import com.devinspira.cliente.service.ClienteService;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PostgreSqlCrudIT {
    @Test
    void isolatedPostgreSqlSupportsCustomerCrud() throws Exception {
        // Only the temporary local database created here is used.
        try (EmbeddedPostgres postgres = EmbeddedPostgres.builder()
                .setServerConfig("listen_addresses", "127.0.0.1").start()) {
            String url = "jdbc:postgresql://127.0.0.1:" + postgres.getPort() + "/postgres";
            try (var context = new SpringApplicationBuilder(GerenciadorApplication.class)
                    .web(WebApplicationType.NONE)
                    .run("--GERENCIADOR_DB_URL=" + url,
                            "--GERENCIADOR_DB_USERNAME=postgres",
                            "--GERENCIADOR_DB_PASSWORD=",
                            "--spring.datasource.url=" + url,
                            "--spring.datasource.username=postgres",
                            "--spring.datasource.password=",
                            "--spring.jpa.hibernate.ddl-auto=validate",
                            "--spring.flyway.enabled=true",
                            "--spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect",
                            "--spring.config.location=classpath:/application.properties")) {
                try (Connection connection = context.getBean(DataSource.class).getConnection()) {
                    assertEquals("PostgreSQL", connection.getMetaData().getDatabaseProductName());
                    assertEquals(url, connection.getMetaData().getURL());
                    assertTrue(connection.isValid(2));
                    try (var statement = connection.createStatement();
                         var rows = statement.executeQuery("SELECT count(*) FROM flyway_schema_history WHERE version = '1' AND success")) {
                        assertTrue(rows.next());
                        assertEquals(1, rows.getInt(1));
                    }
                    System.out.println("Disposable database version: " + connection.getMetaData().getDatabaseProductVersion());
                }
                ClienteService service = context.getBean(ClienteService.class);
                Cliente fixture = new Cliente();
                fixture.setNome("Cliente sintético");
                fixture.setEmail(UUID.randomUUID() + "@example.invalid");
                Cliente created = service.save(fixture);
                Long id = created.getId();
                assertNotNull(id);
                assertEquals(fixture.getEmail(), service.findById(id).orElseThrow().getEmail());
                assertTrue(service.findAll().stream().anyMatch(c -> id.equals(c.getId())));

                created.setNome("Cliente atualizado");
                service.save(created);
                assertEquals("Cliente atualizado", service.findById(id).orElseThrow().getNome());

                service.deleteById(id);
                assertTrue(service.findById(id).isEmpty());
                assertTrue(service.findAll().stream().noneMatch(c -> id.equals(c.getId())));
            }
        }
    }

    @Test
    void applicationResolvesExternalDatabaseConfigurationWithoutDatasourceOverrides() throws Exception {
        // Disposable PostgreSQL only; enforce SCRAM for the synthetic application role.
        try (EmbeddedPostgres postgres = EmbeddedPostgres.builder()
                .setServerConfig("listen_addresses", "127.0.0.1")
                .setServerConfig("password_encryption", "scram-sha-256").start()) {
            String adminUrl = "jdbc:postgresql://127.0.0.1:" + postgres.getPort() + "/postgres";
            String syntheticPassword = UUID.randomUUID().toString();
            try (var admin = java.sql.DriverManager.getConnection(adminUrl, "postgres", "");
                 var statement = admin.createStatement()) {
                statement.execute("CREATE ROLE fixture_app LOGIN PASSWORD '" + syntheticPassword + "'");
                statement.execute("CREATE DATABASE fixture_external OWNER fixture_app");
                // The server and its configuration file belong to this disposable fixture.
                java.nio.file.Path hba;
                try (var rows = statement.executeQuery("SHOW hba_file")) {
                    assertTrue(rows.next());
                    hba = java.nio.file.Path.of(rows.getString(1));
                }
                String existingRules = java.nio.file.Files.readString(hba);
                java.nio.file.Files.writeString(hba,
                        "host fixture_external fixture_app 127.0.0.1/32 scram-sha-256\n"
                        + existingRules);
                try (var rows = statement.executeQuery("SELECT pg_reload_conf()")) {
                    assertTrue(rows.next());
                    assertTrue(rows.getBoolean(1));
                }
            }
            String applicationUrl = "jdbc:postgresql://127.0.0.1:" + postgres.getPort() + "/fixture_external";
            // Reload is asynchronous. Fail closed unless a fresh incorrect login is rejected
            // with PostgreSQL's invalid_password SQLSTATE before starting the application.
            boolean passwordRequired = false;
            for (int attempt = 0; attempt < 50 && !passwordRequired; attempt++) {
                try (var ignored = java.sql.DriverManager.getConnection(
                        applicationUrl, "fixture_app", syntheticPassword + "-incorrect")) {
                    Thread.sleep(100);
                } catch (java.sql.SQLException rejected) {
                    assertEquals("28P01", rejected.getSQLState());
                    passwordRequired = true;
                }
            }
            assertTrue(passwordRequired, "Disposable PostgreSQL must reject an incorrect password");
            try (var context = new SpringApplicationBuilder(GerenciadorApplication.class)
                    .web(WebApplicationType.NONE)
                    .run("--GERENCIADOR_DB_URL=" + applicationUrl,
                         "--GERENCIADOR_DB_USERNAME=fixture_app",
                         "--GERENCIADOR_DB_PASSWORD=" + syntheticPassword,
                         "--spring.config.location=classpath:/application.properties")) {
                var environment = context.getEnvironment();
                assertEquals(applicationUrl, environment.getProperty("spring.datasource.url"));
                assertEquals("fixture_app", environment.getProperty("spring.datasource.username"));
                assertTrue(syntheticPassword.equals(environment.getProperty("spring.datasource.password")),
                        "The password placeholder must resolve from the synthetic external property");
                try (Connection connection = context.getBean(DataSource.class).getConnection();
                     var statement = connection.createStatement()) {
                    assertEquals(applicationUrl, connection.getMetaData().getURL());
                    try (var rows = statement.executeQuery("SELECT current_user, current_database()")) {
                        assertTrue(rows.next());
                        assertEquals("fixture_app", rows.getString(1));
                        assertEquals("fixture_external", rows.getString(2));
                    }
                    try (var rows = statement.executeQuery("SELECT count(*) FROM flyway_schema_history WHERE version = '1' AND success")) {
                        assertTrue(rows.next());
                        assertEquals(1, rows.getInt(1));
                    }
                }
                Cliente fixture = new Cliente();
                fixture.setNome("External configuration fixture");
                fixture.setEmail("external@example.invalid");
                var service = context.getBean(ClienteService.class);
                var saved = service.save(fixture);
                assertNotNull(saved.getId());
                assertEquals(fixture.getEmail(), service.findById(saved.getId()).orElseThrow().getEmail());
            }
        }
    }
}
