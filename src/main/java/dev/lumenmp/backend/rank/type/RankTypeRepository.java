package dev.lumenmp.backend.rank.type;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RankTypeRepository extends ReactiveMongoRepository<RankType, String> {}
