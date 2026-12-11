package uk.ac.ox.ctl.canvasproxy;

import org.apache.hc.client5.http.classic.HttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.http.converter.FormHttpMessageConverter;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.endpoint.RestClientAuthorizationCodeTokenResponseClient;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.web.client.RestClient;
import uk.ac.ox.ctl.canvasproxy.security.oauth2.client.endpoint.CanvasAuthorizationCodeTokenResponseClient;
import uk.ac.ox.ctl.canvasproxy.security.oauth2.client.endpoint.OAuth2AccessTokenRefresher;
import uk.ac.ox.ctl.canvasproxy.security.oauth2.client.http.CanvasOAuth2ErrorResponseErrorHandler;

import java.util.Arrays;

@Configuration
public class OAuth2Configuration {

    @Bean
    public OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> accessTokenResponseClient() {
        HttpClient requestFactory = HttpClientBuilder.create().disableContentCompression().build();
        RestClient restClient = RestClient.builder()
                .messageConverters(Arrays.asList(
                        new FormHttpMessageConverter(),
                        new OAuth2AccessTokenResponseHttpMessageConverter()))
                .requestFactory(new HttpComponentsClientHttpRequestFactory(requestFactory))
                .defaultStatusHandler(new CanvasOAuth2ErrorResponseErrorHandler())
                .build();
        RestClientAuthorizationCodeTokenResponseClient client = new RestClientAuthorizationCodeTokenResponseClient();
        client.setRestClient(restClient);
        client.setParametersCustomizer(parameters -> parameters.add("replace_tokens", "true"));
        return new CanvasAuthorizationCodeTokenResponseClient(client);
    }
    
    @Bean
    @Primary
    public OAuth2AccessTokenRefresher oAuth2AccessTokenRefresher() {
        return new OAuth2AccessTokenRefresher();
    }

    @Bean("proxyBearerTokenResolver")
    @Qualifier("proxy")
    public BearerTokenResolver bearerTokenResolver() {
        DefaultBearerTokenResolver tokenResolver = new DefaultBearerTokenResolver();
        // We need this, but it's not ideal
        tokenResolver.setAllowUriQueryParameter(true);
        // However I'm not sure we will fit the whole JWT in the URL.
        tokenResolver.setAllowFormEncodedBodyParameter(true);
        return tokenResolver;
    }

}
