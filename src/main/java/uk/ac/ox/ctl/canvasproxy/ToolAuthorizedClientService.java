/*
 * Copyright 2002-2018 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package uk.ac.ox.ctl.canvasproxy;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.ClientAuthorizationRequiredException;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2ClientCredentialsGrantRequest;
import org.springframework.security.oauth2.client.endpoint.RestClientClientCredentialsTokenResponseClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;

class ToolAuthorizedClientService {
    private final ClientRegistrationRepository registrations;
    private final OAuth2AuthorizedClientRepository clients;
    private final ToolPrincipalClientIdResolver clientIdResolver;
    private final RestClientClientCredentialsTokenResponseClient clientCredentials =
            new RestClientClientCredentialsTokenResponseClient();

    ToolAuthorizedClientService(ClientRegistrationRepository registrations, OAuth2AuthorizedClientRepository clients,
                                ToolPrincipalClientIdResolver clientIdResolver) {
        this.registrations = registrations;
        this.clients = clients;
        this.clientIdResolver = clientIdResolver;
    }

    OAuth2AuthorizedClient getClient(Authentication principal, HttpServletRequest request,
                                     HttpServletResponse response, boolean renew) {
        String registrationId = clientIdResolver.findClientId(principal);
        if (registrationId == null) {
            throw new OAuth2AuthorizationException(new OAuth2Error("invalid_request", "No client registration ID", null));
        }
        ClientRegistration registration = registrations.findByRegistrationId(registrationId);
        if (registration == null) {
            throw new OAuth2AuthorizationException(
                    new OAuth2Error("invalid_request", "Unknown client registration ID: " + registrationId, null));
        }

        if (renew) {
            clients.removeAuthorizedClient(registrationId, principal, request, response);
        } else {
            OAuth2AuthorizedClient client = clients.loadAuthorizedClient(registrationId, principal, request);
            if (client != null) {
                return client;
            }
        }

        if (AuthorizationGrantType.AUTHORIZATION_CODE.equals(registration.getAuthorizationGrantType())) {
            throw new ClientAuthorizationRequiredException(registrationId);
        }
        if (AuthorizationGrantType.CLIENT_CREDENTIALS.equals(registration.getAuthorizationGrantType())) {
            OAuth2AccessTokenResponse token = clientCredentials.getTokenResponse(new OAuth2ClientCredentialsGrantRequest(registration));
            OAuth2AuthorizedClient client = new OAuth2AuthorizedClient(registration, principal.getName(), token.getAccessToken());
            clients.saveAuthorizedClient(client, principal, request, response);
            return client;
        }
        throw new OAuth2AuthorizationException(new OAuth2Error("unsupported_grant_type"));
    }
}
