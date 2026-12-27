package dev.lumenmp.backend.language;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LanguageRepository extends ReactiveMongoRepository<Language, String> {}
