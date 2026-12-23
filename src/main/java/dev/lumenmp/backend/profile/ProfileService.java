package dev.lumenmp.backend.profile;

import dev.lumenmp.backend.exception.APIException;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private static final String CACHE_NAME = "profiles";

    private final ProfileRepository profileRepository;

    // Only the last @CachePut applies to a Mono, so the id entry is evicted and reloaded on the next read
    @Caching(
            put = @CachePut(value = CACHE_NAME, key = "#name.toLowerCase()"),
            evict = @CacheEvict(value = CACHE_NAME, key = "#id"))
    public Mono<Profile> createProfile(final UUID id, final String name) {
        if (id == null) {
            throw new APIException(APIException.ErrorCode.INVALID_PROFILE_ID);
        }

        if (name == null || name.length() < 3 || name.length() > 16) {
            throw new APIException(APIException.ErrorCode.INVALID_PROFILE_NAME);
        }

        return this.hasProfile(id)
                .flatMap(idExists -> idExists
                        ? Mono.error(new APIException(APIException.ErrorCode.PROFILE_ID_ALREADY_USED))
                        : this.hasProfile(name))
                .flatMap(nameExists -> nameExists
                        ? Mono.error(new APIException(APIException.ErrorCode.PROFILE_NAME_ALREADY_USED))
                        : this.profileRepository.insert(new Profile(id, name)))
                .onErrorMap(
                        DuplicateKeyException.class,
                        _ -> new APIException(APIException.ErrorCode.PROFILE_ID_ALREADY_USED));
    }

    // Only the last @CachePut applies to a Mono, so the id entry is evicted and reloaded on the next read
    @Caching(
            put = @CachePut(value = CACHE_NAME, key = "#profile.name.toLowerCase()"),
            evict = @CacheEvict(value = CACHE_NAME, key = "#profile.id"))
    public Mono<Profile> saveProfile(final Profile profile) {
        return this.profileRepository
                .save(profile)
                .onErrorMap(
                        DuplicateKeyException.class,
                        _ -> new APIException(APIException.ErrorCode.PROFILE_NAME_ALREADY_USED));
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
}
