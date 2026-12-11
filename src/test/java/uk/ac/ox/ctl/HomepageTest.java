package uk.ac.ox.ctl;

import org.htmlunit.html.HtmlPage;
import org.htmlunit.WebClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(locations = {"classpath:application.properties", "classpath:application-test.properties"})
public class HomepageTest {

    private WebClient localHostWebClient;

    @LocalServerPort
    private int port;

    @BeforeEach
    public void setUp() {
        localHostWebClient = new WebClient();
    }

    @Test
    void frontPageWorks() throws IOException {
        // Check that everything starts up and we respond to a request for the homepage (doesn't need authentication)
        HtmlPage page = localHostWebClient.getPage("http://localhost:" + port + "/");
        assertEquals("Tool Support", page.getTitleText());
    }

}
