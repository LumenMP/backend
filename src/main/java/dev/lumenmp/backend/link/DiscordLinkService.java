package dev.lumenmp.backend.link;

import dev.lumenmp.backend.exception.APIException;
import dev.lumenmp.backend.profile.Profile;
import dev.lumenmp.backend.profile.ProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DiscordLinkService {

    private static final String KEY_PREFIX = "discord-link-codes:";
    private static final String ACTIVE_CODE_KEY_PREFIX = "discord-link-active-codes:";
    private static final String UNAMBIGUOUS_CHARACTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private static final int CODE_LENGTH = 8;
    private static final int MAX_COLLISION_RETRIES = 3;

    private static final Duration CODE_DURATION = Duration.ofMinutes(10);

    private final SecureRandom random = new SecureRandom();
    private final ReactiveStringRedisTemplate redis;
    private final ProfileService profileService;

    public Mono<DiscordLinkCode> createLinkCode(final UUID profileId) {
        return this.profileService
                .hasProfile(profileId)
                .flatMap(exists -> exists
                        ? this.storeNewCode(profileId)
                        : Mono.error(new APIException(APIException.ErrorCode.PROFILE_NOT_FOUND)));
    }

    public Mono<Profile> link(final String code, final String discordId) {
        if (code == null) {
            throw new APIException(APIException.ErrorCode.DISCORD_LINK_CODE_NOT_FOUND);
        }

        ProfileService.requireDiscordId(discordId);

        final String normalizedCode = code.toUpperCase(Locale.ROOT);
        return this.redis
                .opsForValue()
                .getAndDelete(KEY_PREFIX + normalizedCode)
                .filterWhen(profileId -> this.isActiveCode(profileId, normalizedCode))
                .switchIfEmpty(Mono.error(() -> new APIException(APIException.ErrorCode.DISCORD_LINK_CODE_NOT_FOUND)))
                .flatMap(profileId -> this.profileService.linkDiscord(UUID.fromString(profileId), discordId));
    }

    public Mono<Profile> unlink(final UUID profileId) {
        return this.profileService.unlinkDiscord(profileId);
    }

    private Mono<DiscordLinkCode> storeNewCode(final UUID profileId) {
        return Mono.defer(() -> {
                    final var linkCode = new DiscordLinkCode(
                            this.generateCode(), Instant.now().plus(CODE_DURATION));
                    return this.redis
                            .opsForValue()
                            .setIfAbsent(KEY_PREFIX + linkCode.code(), profileId.toString(), CODE_DURATION)
                            .filter(Boolean::booleanValue)
                            .map(_ -> linkCode);
                })
                .repeatWhenEmpty(MAX_COLLISION_RETRIES, attempts -> attempts)
                .flatMap(linkCode -> this.redis
                        .opsForValue()
                        .set(ACTIVE_CODE_KEY_PREFIX + profileId, linkCode.code(), CODE_DURATION)
                        .thenReturn(linkCode));
    }

    private Mono<Boolean> isActiveCode(final String profileId, final String code) {
        return this.redis.opsForValue().get(ACTIVE_CODE_KEY_PREFIX + profileId).map(code::equals);
    }

    private String generateCode() {
        return this.random
                .ints(CODE_LENGTH, 0, UNAMBIGUOUS_CHARACTERS.length())
                .mapToObj(UNAMBIGUOUS_CHARACTERS::charAt)
                .map(String::valueOf)
                .collect(Collectors.joining());
    }
}
