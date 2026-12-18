package uk.ac.ox.ctl;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(locations = {"classpath:application.properties", "classpath:application-test.properties"})
class ToolApplicationTests {

    @LocalServerPort
    private int port;

    @Test
    void contextLoads() {
    }
    
    @Test
    public void testNoCookies() {
        // We shouldn't be setting cookies on this URL as it doesn't need or use a session
        WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build()
                .get().uri("/admin/tools/")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectCookie().doesNotExist("JSESSIONID");
    }

    @Test
    void sentryActuatorIsAvailable() {
        WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build()
                .get().uri("/actuator/sentry")
                .exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.enabled").exists();
    }

}
