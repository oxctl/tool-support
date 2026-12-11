package uk.ac.ox.ctl.canvasproxy;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.endpoint.OAuth2RefreshTokenGrantRequest;
import org.springframework.security.oauth2.client.endpoint.RestClientRefreshTokenTokenResponseClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationExchange;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationResponse;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CanvasTokenExchangeTest {
    private MockWebServer server;
    private ClientRegistration registration;

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        registration = ClientRegistration.withRegistrationId("canvas")
                .clientId("client").clientSecret("secret")
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .authorizationUri(server.url("/authorize").toString())
                .tokenUri(server.url("/token").toString())
                .redirectUri("https://example.test/callback")
                .scope("one", "two")
                .build();
    }

    @AfterEach
    void tearDown() throws IOException {
        server.shutdown();
    }

    @Test
    void authorizationCodePreservesCanvasParametersAndRequestedScopes() throws Exception {
        server.enqueue(new MockResponse().setHeader("Content-Type", "application/json")
                .setBody("{\"access_token\":\"access\",\"token_type\":\"Bearer\",\"refresh_token\":\"refresh\","
                        + "\"user\":{\"id\":42,\"name\":\"Example\"}}"));
        OAuth2AuthorizationRequest request = OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri(registration.getProviderDetails().getAuthorizationUri())
                .clientId("client").redirectUri("https://example.test/callback").state("state").build();
        OAuth2AuthorizationResponse response = OAuth2AuthorizationResponse.success("code")
                .redirectUri("https://example.test/callback").state("state").build();

        OAuth2AccessTokenResponse result = new OAuth2Configuration().accessTokenResponseClient()
                .getTokenResponse(new OAuth2AuthorizationCodeGrantRequest(registration,
                        new OAuth2AuthorizationExchange(request, response)));

        assertEquals(Set.of("one", "two"), result.getAccessToken().getScopes());
        assertEquals("refresh", result.getRefreshToken().getTokenValue());
        assertEquals(Map.of("id", 42, "name", "Example"), result.getAdditionalParameters().get("user"));
        String body = server.takeRequest().getBody().readUtf8();
        assertTrue(body.contains("replace_tokens=true"));
        assertTrue(body.contains("code=code"));
        assertTrue(body.contains("client_id=client"));
    }

    @Test
    void authorizationCodeUsesReturnedScopes() {
        server.enqueue(new MockResponse().setHeader("Content-Type", "application/json")
                .setBody("{\"access_token\":\"access\",\"token_type\":\"Bearer\",\"scope\":\"two\"}"));
        OAuth2AuthorizationRequest request = OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri(registration.getProviderDetails().getAuthorizationUri())
                .clientId("client").redirectUri("https://example.test/callback").state("state").build();
        OAuth2AuthorizationResponse response = OAuth2AuthorizationResponse.success("code")
                .redirectUri("https://example.test/callback").state("state").build();

        OAuth2AccessTokenResponse result = new OAuth2Configuration().accessTokenResponseClient()
                .getTokenResponse(new OAuth2AuthorizationCodeGrantRequest(registration,
                        new OAuth2AuthorizationExchange(request, response)));

        assertEquals(Set.of("two"), result.getAccessToken().getScopes());
    }

    @Test
    void refreshKeepsExistingScopesAndRefreshTokenWhenOmitted() throws Exception {
        server.enqueue(new MockResponse().setHeader("Content-Type", "application/json")
                .setBody("{\"access_token\":\"new-access\",\"token_type\":\"Bearer\"}"));
        Instant now = Instant.now();
        OAuth2AccessToken oldToken = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER,
                "old-access", now, now.plusSeconds(60), Set.of("one"));
        OAuth2RefreshToken refreshToken = new OAuth2RefreshToken("old-refresh", now);
        OAuth2AccessTokenResponse result = new RestClientRefreshTokenTokenResponseClient()
                .getTokenResponse(new OAuth2RefreshTokenGrantRequest(registration, oldToken, refreshToken, Set.of()));

        assertEquals("new-access", result.getAccessToken().getTokenValue());
        assertEquals(Set.of("one"), result.getAccessToken().getScopes());
        assertEquals("old-refresh", result.getRefreshToken().getTokenValue());
        String body = server.takeRequest().getBody().readUtf8();
        assertTrue(body.contains("refresh_token=old-refresh"));
        assertFalse(body.contains("scope="));
    }

    @Test
    void refreshUsesReturnedScopesAndRotatedRefreshToken() {
        server.enqueue(new MockResponse().setHeader("Content-Type", "application/json")
                .setBody("{\"access_token\":\"new-access\",\"token_type\":\"Bearer\","
                        + "\"refresh_token\":\"new-refresh\",\"scope\":\"two\","
                        + "\"user\":{\"id\":42,\"name\":\"Example\"}}"));
        Instant now = Instant.now();
        OAuth2AccessToken oldToken = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER,
                "old-access", now, now.plusSeconds(60), Set.of("one"));
        OAuth2AccessTokenResponse result = new RestClientRefreshTokenTokenResponseClient()
                .getTokenResponse(new OAuth2RefreshTokenGrantRequest(registration, oldToken,
                        new OAuth2RefreshToken("old-refresh", now), Set.of()));

        assertEquals(Set.of("two"), result.getAccessToken().getScopes());
        assertEquals("new-refresh", result.getRefreshToken().getTokenValue());
        assertEquals(Map.of("id", 42, "name", "Example"), result.getAdditionalParameters().get("user"));
    }

    @Test
    void authorizationCodeRejectsMissingAccessToken() {
        server.enqueue(new MockResponse().setHeader("Content-Type", "application/json")
                .setBody("{\"token_type\":\"Bearer\",\"user\":{\"id\":42,\"name\":\"Example\"}}"));
        OAuth2AuthorizationRequest request = OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri(registration.getProviderDetails().getAuthorizationUri())
                .clientId("client").redirectUri("https://example.test/callback").state("state").build();
        OAuth2AuthorizationResponse response = OAuth2AuthorizationResponse.success("code")
                .redirectUri("https://example.test/callback").state("state").build();

        assertThrows(OAuth2AuthorizationException.class,
                () -> new OAuth2Configuration().accessTokenResponseClient().getTokenResponse(
                        new OAuth2AuthorizationCodeGrantRequest(registration,
                                new OAuth2AuthorizationExchange(request, response))));
    }

    @Test
    void refreshReportsOAuthErrors() {
        server.enqueue(new MockResponse().setResponseCode(400).setHeader("Content-Type", "application/json")
                .setBody("{\"error\":\"invalid_grant\"}"));
        Instant now = Instant.now();
        OAuth2AccessToken oldToken = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER,
                "old-access", now, now.plusSeconds(60), Set.of("one"));
        OAuth2RefreshToken refreshToken = new OAuth2RefreshToken("old-refresh", now);

        OAuth2AuthorizationException error = assertThrows(OAuth2AuthorizationException.class,
                () -> new RestClientRefreshTokenTokenResponseClient().getTokenResponse(
                        new OAuth2RefreshTokenGrantRequest(registration, oldToken, refreshToken, Set.of())));
        assertEquals("invalid_grant", error.getError().getErrorCode());
    }

    @Test
    void authorizationCodeReportsOAuthErrors() {
        server.enqueue(new MockResponse().setResponseCode(400).setHeader("Content-Type", "application/json")
                .setBody("{\"error\":\"invalid_grant\"}"));
        OAuth2AuthorizationRequest request = OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri(registration.getProviderDetails().getAuthorizationUri())
                .clientId("client").redirectUri("https://example.test/callback").state("state").build();
        OAuth2AuthorizationResponse response = OAuth2AuthorizationResponse.success("code")
                .redirectUri("https://example.test/callback").state("state").build();

        OAuth2AuthorizationException error = assertThrows(OAuth2AuthorizationException.class,
                () -> new OAuth2Configuration().accessTokenResponseClient().getTokenResponse(
                        new OAuth2AuthorizationCodeGrantRequest(registration,
                                new OAuth2AuthorizationExchange(request, response))));
        assertEquals("invalid_grant", error.getError().getErrorCode());
    }
}
