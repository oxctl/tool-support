package uk.ac.ox.ctl.ltiauth;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.security.oauth2.client.autoconfigure.OAuth2ClientProperties;
import org.springframework.boot.security.oauth2.client.autoconfigure.OAuth2ClientPropertiesMapper;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import uk.ac.ox.ctl.repository.ToolRepository;

import java.util.ArrayList;
import java.util.List;

@TestConfiguration
@EnableConfigurationProperties(OAuth2ClientProperties.class)
public class TestClientRegistrationConfig {

    @Bean
    @Qualifier("lti")
    public InMemoryClientRegistrationRepository inMemoryClientRegistrationRepository(OAuth2ClientProperties properties) {
        List<ClientRegistration> registrations = new ArrayList<>(
                new OAuth2ClientPropertiesMapper(properties).asClientRegistrations().values());
        return new InMemoryClientRegistrationRepository(registrations);
    }
    
    @Bean
    public TestClientRegistrationService testClientRegistrationService(InMemoryClientRegistrationRepository repository) {
        return new TestClientRegistrationService(repository.iterator());
    }

    /**
     * This is needed so that we know if we should be signing LTI tokens.
     */
    @MockitoBean
    private ToolRepository toolRepository;


}
