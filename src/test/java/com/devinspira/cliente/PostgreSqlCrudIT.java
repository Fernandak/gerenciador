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
}
