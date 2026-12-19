package th.ac.ipm.auth.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import th.ac.ipm.auth.service.AuthService;
import th.ac.ipm.auth.service.GoogleOidcUserService;

@Configuration
public class GoogleOAuthConfig {
    @Bean
    @ConditionalOnProperty(name = "app.google-oauth.enabled", havingValue = "true")
    ClientRegistrationRepository googleClientRegistrationRepository(
            @Value("${app.google-oauth.client-id:}") String clientId,
            @Value("${app.google-oauth.client-secret:}") String clientSecret) {
        if (clientId.isBlank() || clientSecret.isBlank()) {
            throw new IllegalStateException("Set GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET to enable Google login");
        }
        var registration = CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId(clientId)
                .clientSecret(clientSecret)
                .scope("openid", "profile", "email")
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .build();
        return new InMemoryClientRegistrationRepository(registration);
    }

    @Bean
    @Order(1)
    @ConditionalOnProperty(name = "app.google-oauth.enabled", havingValue = "true")
    SecurityFilterChain googleLoginSecurityFilterChain(
            HttpSecurity http,
            GoogleOidcUserService googleUsers,
            AuthService authService,
            @Value("${app.cors.allowed-origin:http://localhost:5174}") String frontendOrigin) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll());
        http.oauth2Login(oauth -> oauth
                .userInfoEndpoint(userInfo -> userInfo.oidcUserService(googleUsers))
                .successHandler((request, response, authentication) -> response.sendRedirect(frontendOrigin + "/auth/google/callback"))
                .failureHandler((request, response, exception) -> response.sendRedirect(frontendOrigin + "/login?oauthError=true")));
        http.logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .addLogoutHandler((request, response, authentication) -> authService.logout(request.getHeader("Authorization")))
                .logoutSuccessHandler((request, response, authentication) -> response.setStatus(204)));
        return http.build();
    }

    @Bean
    @Order(1)
    @ConditionalOnProperty(name = "app.google-oauth.enabled", havingValue = "false", matchIfMissing = true)
    SecurityFilterChain noGoogleLoginSecurityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll());
        return http.build();
    }
}
