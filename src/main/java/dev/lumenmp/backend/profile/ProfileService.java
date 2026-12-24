package dev.lumenmp.backend.profile;

import dev.lumenmp.backend.event.EventPublisher;
import dev.lumenmp.backend.event.EventType;
import dev.lumenmp.backend.exception.APIException;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private static final String CACHE_NAME = "profiles";
    private static final Pattern NAME_PATTERN = Pattern.compile("[A-Za-z0-9_]{3,16}");

    private final ProfileRepository profileRepository;
    private final CacheManager cacheManager;
    private final EventPublisher eventPublisher;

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
        return this.profileRepository
                .findById(profile.getId())
                .map(Profile::getName)
                .defaultIfEmpty(profile.getName())
                .flatMap(previousName -> this.profileRepository
                        .save(profile)
                        .onErrorMap(
                                DuplicateKeyException.class,
                                _ -> new APIException(APIException.ErrorCode.PROFILE_NAME_ALREADY_USED))
                        .flatMap(saved -> this.publishChange(saved, previousName)));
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

    private Mono<Profile> publishChange(final Profile profile, final String previousName) {
        final Cache cache = Objects.requireNonNull(this.cacheManager.getCache(CACHE_NAME));
        cache.evictIfPresent(profile.getId());
        cache.evictIfPresent(previousName.toLowerCase());
        cache.evictIfPresent(profile.getName().toLowerCase());
        return this.eventPublisher
                .publish(EventType.PROFILE_CHANGED, profile.getId().toString())
                .thenReturn(profile);
    }

    private static void validateName(final String name) {
        if (name == null || !NAME_PATTERN.matcher(name).matches()) {
            throw new APIException(APIException.ErrorCode.INVALID_PROFILE_NAME);
        }
    }
}
