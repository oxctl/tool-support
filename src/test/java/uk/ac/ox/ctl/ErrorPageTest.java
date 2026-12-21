package uk.ac.ox.ctl;

import org.htmlunit.Page;
import org.htmlunit.SilentCssErrorHandler;
import org.htmlunit.WebClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(locations = {"classpath:application.properties", "classpath:application-test.properties"})
public class ErrorPageTest {

    private WebClient localHostWebClient;

    @LocalServerPort
    private int port;

    @BeforeEach
    public void setUp() {
        localHostWebClient = new WebClient();
        // The Instructure CSS has loads of errors in it so we should ignore them.
        localHostWebClient.setCssErrorHandler(new SilentCssErrorHandler());
    }

    @Test
    @DisplayName("Check that the error page renders correctly.")
    void errorPageWorks() throws IOException {
        // This is going to be a 404, but we still want to check the contents of the response.
        localHostWebClient.getOptions().setThrowExceptionOnFailingStatusCode(false);
        // Check that we generate a good 404 error page.
        Page page = localHostWebClient.getPage("http://localhost:" + port + "/images/not-found.svg");
        assertEquals(404, page.getWebResponse().getStatusCode());
        assertFalse(page.isHtmlPage());
    }

}
