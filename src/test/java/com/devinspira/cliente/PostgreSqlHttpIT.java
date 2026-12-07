package com.devinspira.cliente;

import com.devinspira.cliente.repository.ClienteRepository;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class PostgreSqlHttpIT {
    private static final Pattern CSRF = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"");

    @Test
    void renderedFormsAndCsrfProtectRealPostgresqlMutations() throws Exception {
        try (EmbeddedPostgres pg = EmbeddedPostgres.builder().setServerConfig("listen_addresses","127.0.0.1").start()) {
            String url = "jdbc:postgresql://127.0.0.1:" + pg.getPort() + "/postgres";
            try (var ctx = new SpringApplicationBuilder(GerenciadorApplication.class)
                    .web(WebApplicationType.SERVLET)
                    .run("--server.address=127.0.0.1", "--server.port=0",
                        "--GERENCIADOR_DB_URL="+url, "--GERENCIADOR_DB_USERNAME=postgres",
                        "--GERENCIADOR_DB_PASSWORD=", "--spring.datasource.url="+url,
                        "--spring.datasource.username=postgres", "--spring.datasource.password=",
                        "--spring.jpa.hibernate.ddl-auto=validate", "--spring.flyway.enabled=true",
                        "--spring.config.location=classpath:/application.properties")) {
                int port = ((ServletWebServerApplicationContext) ctx).getWebServer().getPort();
                String base = "http://127.0.0.1:"+port;
                HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ORIGINAL_SERVER))
                    .connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build();
                ClienteRepository repository = ctx.getBean(ClienteRepository.class);
                JdbcTemplate jdbc = ctx.getBean(JdbcTemplate.class);
                assertEquals(1,jdbc.queryForObject("select count(*) from flyway_schema_history where version='1' and success", Integer.class));
                assertEquals(0L,repository.count());

                var form = get(client,base+"/clientes/novo");
                assertEquals(200,form.statusCode());
                String token=csrf(form.body());
                assertEquals(403,post(client,base+"/clientes","nome=Fixture&email=fixture%40example.invalid").statusCode());
                assertEquals(403,post(client,base+"/clientes","nome=Fixture&email=fixture%40example.invalid&_csrf=invalid").statusCode());
                assertEquals(0L,repository.count());
                var invalid=post(client,base+"/clientes","nome=&email=invalid&_csrf="+encode(token));
                assertEquals(200,invalid.statusCode());
                assertTrue(invalid.body().contains("role=\"alert\""));
                assertEquals(0L,repository.count());

                var created=post(client,base+"/clientes","nome=Fixture&email=fixture%40example.invalid&_csrf="+encode(token));
                assertEquals(302,created.statusCode());
                assertEquals(1L,repository.count());
                var customer=repository.findAll().get(0);
                long id=customer.getId();
                assertEquals("fixture@example.invalid",customer.getEmail());
                var listing=get(client,base+"/clientes");
                assertEquals(200,listing.statusCode());
                assertTrue(listing.body().contains("fixture@example.invalid"));
                assertTrue(listing.body().contains("/clientes/"+id+"/deletar"));

                var edit=get(client,base+"/clientes/"+id+"/editar");
                assertEquals(200,edit.statusCode());
                assertEquals(302,post(client,base+"/clientes","id="+id+"&nome=Updated&email=updated%40example.invalid&_csrf="+encode(csrf(edit.body()))).statusCode());
                assertEquals("Updated",repository.findById(id).orElseThrow().getNome());
                assertEquals(405,get(client,base+"/clientes/"+id+"/deletar").statusCode());
                assertEquals(403,post(client,base+"/clientes/"+id+"/deletar","").statusCode());
                assertTrue(repository.existsById(id));
                var afterEdit=get(client,base+"/clientes");
                assertEquals(302,post(client,base+"/clientes/"+id+"/deletar","_csrf="+encode(csrf(afterEdit.body()))).statusCode());
                assertEquals(0L,repository.count());
            }
        }
    }

    private static String csrf(String html) {
        var matcher=CSRF.matcher(html);
        assertTrue(matcher.find(),"Rendered form must contain a CSRF token");
        return matcher.group(1);
    }
    private static String encode(String value) {return URLEncoder.encode(value,StandardCharsets.UTF_8);}
    private static HttpResponse<String> get(HttpClient client,String url) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).GET().build(),HttpResponse.BodyHandlers.ofString());
    }
    private static HttpResponse<String> post(HttpClient client,String url,String body) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
            .header("Content-Type","application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
    }
}
