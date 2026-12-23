package dev.lumenmp.backend.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.BadOpaqueTokenException;
import org.springframework.security.oauth2.server.resource.introspection.OAuth2IntrospectionAuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class ApiKeyIntrospector implements OpaqueTokenIntrospector {

    private static final Duration LOOKUP_TIMEOUT = Duration.ofSeconds(5);

    private final ApiKeyService apiKeyService;

    @Override
    public OAuth2AuthenticatedPrincipal introspect(final String token) {
        final ApiKey apiKey = this.apiKeyService.findActiveKey(token).block(LOOKUP_TIMEOUT);
        if (apiKey == null) {
            throw new BadOpaqueTokenException("Invalid API key");
        }

        final List<GrantedAuthority> authorities = apiKey.scopes().stream()
                .<GrantedAuthority>map(scope -> new SimpleGrantedAuthority(scope.getValue()))
                .toList();
        return new OAuth2IntrospectionAuthenticatedPrincipal(
                apiKey.service(), Map.of("sub", apiKey.service()), authorities);
    }
}
