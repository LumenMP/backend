package dev.lumenmp.backend.profile;

import dev.lumenmp.backend.event.EventPublisher;
import dev.lumenmp.backend.event.EventType;
import dev.lumenmp.backend.exception.APIException;
import dev.lumenmp.backend.language.LanguageService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private static final String CACHE_NAME = "profiles";
    private static final Pattern NAME_PATTERN = Pattern.compile("[A-Za-z0-9_]{3,16}");
    private static final Pattern DISCORD_ID_PATTERN = Pattern.compile("[0-9]{17,20}");

    private final ProfileRepository profileRepository;
    private final LanguageService languageService;
    private final CacheManager cacheManager;
    private final EventPublisher eventPublisher;

    private static void validateName(final String name) {
        if (name == null || !NAME_PATTERN.matcher(name).matches()) {
            throw new APIException(APIException.ErrorCode.INVALID_PROFILE_NAME);
        }
    }

    private static void validateDiscordId(final String discordId) {
        if (discordId != null) {
            requireDiscordId(discordId);
        }
    }

    public static void requireDiscordId(final String discordId) {
        if (discordId == null || !DISCORD_ID_PATTERN.matcher(discordId).matches()) {
            throw new APIException(APIException.ErrorCode.INVALID_DISCORD_ID);
        }
    }

    public Mono<Profile> createProfile(final UUID id, final String name) {
        if (id == null) {
            throw new APIException(APIException.ErrorCode.INVALID_PROFILE_ID);
        }

        validateName(name);

        return this.hasProfile(id)
                .flatMap(idExists -> idExists
                        ? Mono.error(new APIException(APIException.ErrorCode.PROFILE_ID_ALREADY_USED))
                        : this.hasProfile(name))
                .flatMap(nameExists -> nameExists
                        ? Mono.error(new APIException(APIException.ErrorCode.PROFILE_NAME_ALREADY_USED))
                        : this.profileRepository.insert(new Profile(id, name)))
                .onErrorMap(
                        DuplicateKeyException.class,
                        _ -> new APIException(APIException.ErrorCode.PROFILE_ID_ALREADY_USED))
                .flatMap(profile -> this.publishChange(profile, name));
    }

    public Mono<Profile> saveProfile(final Profile profile) {
        validateName(profile.getName());
        validateDiscordId(profile.getDiscordId());
        return this.profileRepository
                .findById(profile.getId())
                .defaultIfEmpty(new Profile(profile.getId(), profile.getName()))
                .flatMap(previous -> {
                    profile.setNameHistory(previous.nameHistoryIncluding(profile.getName()));
                    profile.setLastLogin(previous.getLastLogin());
                    return this.profileRepository
                            .save(profile)
                            .onErrorResume(
                                    DuplicateKeyException.class,
                                    _ -> this.findSaveConflict(profile)
                                            .flatMap(code -> Mono.error(new APIException(code))))
                            .flatMap(saved -> this.publishChange(saved, previous.getName()));
                });
    }

    public Mono<Boolean> hasProfile(final UUID id) {
        return this.profileRepository.existsById(id);
    }

    public Mono<Boolean> hasProfile(final String name) {
        return this.profileRepository.existsByNameEqualsIgnoreCase(name);
    }

    @Cacheable(value = CACHE_NAME, key = "#id")
    public Mono<Profile> findProfileById(final UUID id) {
        return this.profileRepository.findById(id);
    }

    @Cacheable(value = CACHE_NAME, key = "#name.toLowerCase()")
    public Mono<Profile> findProfileByName(final String name) {
        return this.profileRepository.findByNameEqualsIgnoreCase(name);
    }

    public Mono<Profile> findProfileByDiscordId(final String discordId) {
        return this.profileRepository.findByDiscordId(discordId);
    }

    public Mono<Profile> linkDiscord(final UUID id, final String discordId) {
        requireDiscordId(discordId);
        return this.profileRepository
                .findAndSetDiscordIdById(id, discordId)
                .onErrorMap(
                        DuplicateKeyException.class,
                        _ -> new APIException(APIException.ErrorCode.DISCORD_ID_ALREADY_USED))
                .then(this.profileRepository.findById(id))
                .switchIfEmpty(Mono.error(() -> new APIException(APIException.ErrorCode.PROFILE_NOT_FOUND)))
                .flatMap(profile -> this.publishChange(profile, profile.getName()));
    }

    public Mono<Profile> unlinkDiscord(final UUID id) {
        return this.profileRepository
                .findAndUnsetDiscordIdById(id)
                .then(this.profileRepository.findById(id))
                .switchIfEmpty(Mono.error(() -> new APIException(APIException.ErrorCode.PROFILE_NOT_FOUND)))
                .flatMap(profile -> this.publishChange(profile, profile.getName()));
    }

    public Mono<Profile> updateLocale(final UUID id, final String locale) {
        return this.languageService
                .requireLanguage(locale)
                .flatMap(language -> this.profileRepository.findAndSetLocaleById(id, language.getId()))
                .then(this.profileRepository.findById(id))
                .switchIfEmpty(Mono.error(() -> new APIException(APIException.ErrorCode.PROFILE_NOT_FOUND)))
                .flatMap(profile -> this.publishChange(profile, profile.getName()));
    }

    public Mono<Profile> recordLogin(final UUID id) {
        return this.profileRepository
                .findAndSetLastLoginById(id, Instant.now())
                .then(this.profileRepository.findById(id))
                .switchIfEmpty(Mono.error(() -> new APIException(APIException.ErrorCode.PROFILE_NOT_FOUND)))
                .flatMap(profile -> this.publishChange(profile, profile.getName()));
    }

    private Mono<APIException.ErrorCode> findSaveConflict(final Profile profile) {
        return Mono.justOrEmpty(profile.getDiscordId())
                .flatMap(this.profileRepository::findByDiscordId)
                .filter(owner -> !owner.getId().equals(profile.getId()))
                .map(_ -> APIException.ErrorCode.DISCORD_ID_ALREADY_USED)
                .defaultIfEmpty(APIException.ErrorCode.PROFILE_NAME_ALREADY_USED);
    }

    private Mono<Profile> publishChange(final Profile profile, final String previousName) {
        final Cache cache = Objects.requireNonNull(this.cacheManager.getCache(CACHE_NAME));
        cache.evictIfPresent(profile.getId());
        cache.evictIfPresent(previousName.toLowerCase());
        cache.evictIfPresent(profile.getName().toLowerCase());
        return this.eventPublisher
                .publish(EventType.PROFILE_CHANGED, profile.getId().toString())
                .thenReturn(profile);
    }
}
