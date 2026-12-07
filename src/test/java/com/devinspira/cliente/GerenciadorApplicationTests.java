package com.devinspira.cliente;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
    "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.flyway.enabled=false"
})
class GerenciadorApplicationTests {
    private static final String URL = "jdbc:h2:mem:gerenciador_" + UUID.randomUUID();
    private static final String USER = "synthetic_test";
    private static final String PASSWORD = UUID.randomUUID().toString();

    @DynamicPropertySource
    static void testDatabase(DynamicPropertyRegistry registry) {
        registry.add("GERENCIADOR_DB_URL", () -> URL);
        registry.add("GERENCIADOR_DB_USERNAME", () -> USER);
        registry.add("GERENCIADOR_DB_PASSWORD", () -> PASSWORD);
    }

    @Autowired Environment environment;
    @Autowired DataSource dataSource;

    @Test
    void contextLoadsWithExternalSyntheticConfiguration() throws Exception {
        assertEquals(URL, environment.getRequiredProperty("spring.datasource.url"));
        assertEquals(USER, environment.getRequiredProperty("spring.datasource.username"));
        assertTrue(PASSWORD.equals(environment.getRequiredProperty("spring.datasource.password")));
        try (Connection connection = dataSource.getConnection()) {
            assertTrue(connection.isValid(2));
            assertEquals("H2", connection.getMetaData().getDatabaseProductName());
        }
    }
}
