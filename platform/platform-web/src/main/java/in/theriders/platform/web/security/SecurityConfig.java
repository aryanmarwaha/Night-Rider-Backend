package in.theriders.platform.web.security;

import in.theriders.platform.web.PublicEndpoint;
import in.theriders.platform.web.PublicEndpointsContributor;
import java.time.Clock;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Resource-server security shared by every service: a stateless bearer-token API. Public endpoints are whatever the
 * services declare via {@link PublicEndpointsContributor} (identity's login POSTs, ride discovery, …); everything
 * else requires a valid The Riders access token (Step 1 tokens and Google tokens are rejected: wrong key/audience).
 * Token *issuing* stays in identity; this side only validates.
 * CSRF protection is disabled because the API uses no cookies or sessions; credentials travel only in the
 * Authorization header, which browsers do not attach automatically.
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(SecurityProperties.class)
public class SecurityConfig {

    private static final String TOKEN_USE_CLAIM = "token_use";
    private static final String TOKEN_USE = "access";

    private final SecurityProperties properties;
    private final ProblemDetailAuthenticationEntryPoint entryPoint;
    private final ProblemDetailAccessDeniedHandler accessDeniedHandler;
    private final List<PublicEndpoint> publicEndpoints;

    public SecurityConfig(SecurityProperties properties,
                          ProblemDetailAuthenticationEntryPoint entryPoint,
                          ProblemDetailAccessDeniedHandler accessDeniedHandler,
                          List<PublicEndpointsContributor> publicEndpointsContributors) {
        this.properties = properties;
        this.entryPoint = entryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
        this.publicEndpoints = publicEndpointsContributors.stream()
                .flatMap(contributor -> contributor.publicEndpoints().stream())
                .toList();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtDecoder accessTokenJwtDecoder) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(cache -> cache.disable())
                .authorizeHttpRequests(auth -> {
                    publicEndpoints.forEach(endpoint -> auth.requestMatchers(endpoint.method(), endpoint.pattern()).permitAll());
                    auth.requestMatchers("/error").permitAll();
                    auth.anyRequest().authenticated();
                })
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.decoder(accessTokenJwtDecoder))
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler));
        return http.build();
    }

    /**
     * Validates The Riders access tokens (HS256, issuer, audience, {@code token_use=access}). A bean so other
     * entry points (chat's WebSocket CONNECT) validate exactly the same way.
     */
    @Bean
    public JwtDecoder accessTokenJwtDecoder(Clock clock) {
        SecurityProperties.AccessTokenProperties token = properties.accessToken();
        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(JwtSupport.hmacKey(token.secret(), "theriders.security.access-token.secret"))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<Jwt>(List.<OAuth2TokenValidator<Jwt>>of(
                JwtSupport.timestampValidator(clock),
                new JwtIssuerValidator(token.issuer()),
                JwtSupport.audienceValidator(token.audience()),
                JwtSupport.claimEquals(TOKEN_USE_CLAIM, TOKEN_USE))));
        return decoder;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        List<String> origins = properties.cors().allowedOrigins().stream()
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        if (!origins.isEmpty()) {
            CorsConfiguration config = new CorsConfiguration();
            config.setAllowedOrigins(origins);
            config.setAllowedMethods(List.of("GET", "POST", "PATCH", "DELETE", "OPTIONS"));
            config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
            config.setAllowCredentials(false);
            config.setMaxAge(3600L);
            source.registerCorsConfiguration("/api/**", config);
        }
        return source;
    }

    /** Empty store: suppresses Spring Boot's generated default user; there is no form/basic login. */
    @Bean
    public UserDetailsService userDetailsService() {
        return new InMemoryUserDetailsManager();
    }
}
