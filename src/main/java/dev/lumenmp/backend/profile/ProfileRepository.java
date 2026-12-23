package dev.lumenmp.backend.profile;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Repository
public interface ProfileRepository extends ReactiveMongoRepository<Profile, UUID> {

    Mono<Boolean> existsByNameEqualsIgnoreCase(String name);

    @Override
    Mono<Profile> findById(UUID uuid);

    Mono<Profile> findByNameEqualsIgnoreCase(String name);
}
