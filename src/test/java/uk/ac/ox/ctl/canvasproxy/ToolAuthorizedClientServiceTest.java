package uk.ac.ox.ctl.canvasproxy;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

class ToolAuthorizedClientServiceTest {
    @Test
    void clientCredentialsReusesExistingClientAndRenewalRequestsNewToken() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.start();
            server.enqueue(new MockResponse().setHeader("Content-Type", "application/json")
                    .setBody("{\"access_token\":\"new-token\",\"token_type\":\"Bearer\"}"));
            ClientRegistration registration = ClientRegistration.withRegistrationId("canvas")
                    .clientId("client").clientSecret("secret")
                    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
                    .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                    .tokenUri(server.url("/token").toString()).build();
            ClientRegistrationRepository registrations = mock(ClientRegistrationRepository.class);
            OAuth2AuthorizedClientRepository clients = mock(OAuth2AuthorizedClientRepository.class);
            ToolPrincipalClientIdResolver resolver = mock(ToolPrincipalClientIdResolver.class);
            Authentication principal = UsernamePasswordAuthenticationToken.authenticated("user", "password", null);
            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();
            OAuth2AuthorizedClient existing = mock(OAuth2AuthorizedClient.class);
            when(resolver.findClientId(principal)).thenReturn("canvas");
            when(registrations.findByRegistrationId("canvas")).thenReturn(registration);
            when(clients.loadAuthorizedClient("canvas", principal, request)).thenReturn(existing);
            ToolAuthorizedClientService service = new ToolAuthorizedClientService(registrations, clients, resolver);

            assertSame(existing, service.getClient(principal, request, response, false));
            assertEquals(0, server.getRequestCount());
            OAuth2AuthorizedClient renewed = service.getClient(principal, request, response, true);

            assertEquals("new-token", renewed.getAccessToken().getTokenValue());
            assertEquals("user", renewed.getPrincipalName());
            assertEquals(1, server.getRequestCount());
            verify(clients).removeAuthorizedClient("canvas", principal, request, response);
            verify(clients).saveAuthorizedClient(renewed, principal, request, response);
        }
    }
}
