package dev.lumenmp.backend.profile;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.data.mongodb.repository.Update;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Repository
public interface ProfileRepository extends ReactiveMongoRepository<Profile, UUID> {

    Mono<Boolean> existsByNameEqualsIgnoreCase(String name);

    @Override
    Mono<Profile> findById(UUID uuid);

    Mono<Profile> findByNameEqualsIgnoreCase(String name);

    Mono<Profile> findByDiscordId(String discordId);

    @Update("{ '$set': { 'discordId': ?1 } }")
    Mono<Long> findAndSetDiscordIdById(UUID id, String discordId);

    @Update("{ '$unset': { 'discordId': '' } }")
    Mono<Long> findAndUnsetDiscordIdById(UUID id);

    @Update("{ '$set': { 'locale': ?1 } }")
    Mono<Long> findAndSetLocaleById(UUID id, String locale);

    @Update("{ '$set': { 'lastLogin': ?1 } }")
    Mono<Long> findAndSetLastLoginById(UUID id, Instant lastLogin);
}
