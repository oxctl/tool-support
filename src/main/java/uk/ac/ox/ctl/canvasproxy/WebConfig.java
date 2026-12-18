package uk.ac.ox.ctl.canvasproxy;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import uk.ac.ox.ctl.canvasproxy.security.oauth2.client.endpoint.RefreshOAuth2AuthorizedClient;
import uk.ac.ox.ctl.canvasproxy.security.oauth2.client.web.method.annotation.OAuth2AccessTokenArgumentResolver;

import java.util.List;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private RefreshOAuth2AuthorizedClient oAuth2AuthorizedClientRepository;

    @Autowired
    @Qualifier("proxy")
    private ClientRegistrationRepository clientRegistrationRepository;

    @Autowired
    private ToolPrincipalClientIdResolver principalClientIdResolver;

    @Override
    public void addArgumentResolvers(
            List<HandlerMethodArgumentResolver> argumentResolvers) {
        {
            OAuth2AccessTokenArgumentResolver accessTokenArgumentResolver = new OAuth2AccessTokenArgumentResolver(clientRegistrationRepository, oAuth2AuthorizedClientRepository);
            accessTokenArgumentResolver.setPrincipalClientIdResolver(principalClientIdResolver);
            argumentResolvers.add(accessTokenArgumentResolver);
        }
    }

    @Bean
    ToolAuthorizedClientService toolAuthorizedClientService() {
        return new ToolAuthorizedClientService(clientRegistrationRepository, oAuth2AuthorizedClientRepository,
                principalClientIdResolver);
    }

    @Bean
    public CustomErrorAttributes errorAttributes() {
        return new CustomErrorAttributes();
    }


}
