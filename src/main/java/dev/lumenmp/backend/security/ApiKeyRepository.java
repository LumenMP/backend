package dev.lumenmp.backend.security;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ApiKeyRepository extends ReactiveMongoRepository<ApiKey, String> {}
