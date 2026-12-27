package dev.lumenmp.backend.security;

import jakarta.servlet.DispatcherType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@ConditionalOnWebApplication
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(final HttpSecurity http) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests.dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()
                        .requestMatchers("/actuator/health/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                        .permitAll()
                        .requestMatchers("/actuator/**")
                        .hasAuthority(Scope.METRICS_READ.getValue())
                        .requestMatchers(HttpMethod.GET, "/api/profiles/**", "/api/languages")
                        .hasAuthority(Scope.PROFILES_READ.getValue())
                        .requestMatchers(HttpMethod.POST, "/api/profiles/discord/link")
                        .hasAuthority(Scope.DISCORD_LINKS_WRITE.getValue())
                        .requestMatchers("/api/profiles/**")
                        .hasAuthority(Scope.PROFILES_WRITE.getValue())
                        .requestMatchers(HttpMethod.POST, "/api/languages")
                        .hasAuthority(Scope.LANGUAGES_WRITE.getValue())
                        .requestMatchers(HttpMethod.GET, "/api/ranks/**", "/api/rank-types/**")
                        .hasAuthority(Scope.RANKS_READ.getValue())
                        .requestMatchers("/api/ranks/**")
                        .hasAuthority(Scope.RANKS_WRITE.getValue())
                        .requestMatchers("/api/rank-types/**")
                        .hasAuthority(Scope.RANK_TYPES_WRITE.getValue())
                        .requestMatchers(HttpMethod.GET, "/api/servers/**")
                        .hasAuthority(Scope.SERVERS_READ.getValue())
                        .requestMatchers("/api/servers/**")
                        .hasAuthority(Scope.SERVERS_WRITE.getValue())
                        .anyRequest()
                        .denyAll())
                .oauth2ResourceServer(server -> server.opaqueToken(Customizer.withDefaults()))
                .build();
    }
}
