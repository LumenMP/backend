package dev.lumenmp.backend.security;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ApiKeyService {

    private static final String KEY_PREFIX = "lmp_";
    private static final int KEY_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ApiKeyRepository apiKeyRepository;

    private static String hash(final String key) {
        try {
            final MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(key.getBytes(StandardCharsets.UTF_8)));
        } catch (final NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    public Mono<CreatedApiKey> createKey(final String service, final Set<Scope> scopes) {
        if (service.isBlank() || scopes.isEmpty()) {
            return Mono.error(new IllegalArgumentException("A service name and at least one scope are required"));
        }

        final byte[] bytes = new byte[KEY_BYTES];
        RANDOM.nextBytes(bytes);
        final String key = KEY_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return this.apiKeyRepository
                .insert(new ApiKey(hash(key), service, scopes, false, Instant.now()))
                .map(apiKey -> new CreatedApiKey(apiKey.id(), key));
    }

    public Mono<ApiKey> findActiveKey(final String key) {
        return this.apiKeyRepository.findById(hash(key)).filter(apiKey -> !apiKey.revoked());
    }

    public Mono<ApiKey> grantScopes(final String id, final Set<Scope> scopes) {
        return this.apiKeyRepository
                .findById(id)
                .map(apiKey -> apiKey.grant(scopes))
                .flatMap(this.apiKeyRepository::save);
    }

    public Mono<ApiKey> revokeKey(final String id) {
        return this.apiKeyRepository.findById(id).map(ApiKey::revoke).flatMap(this.apiKeyRepository::save);
    }

    public record CreatedApiKey(String id, String key) {}
}
