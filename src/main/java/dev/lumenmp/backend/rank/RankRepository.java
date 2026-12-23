package dev.lumenmp.backend.rank;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Repository
public interface RankRepository extends ReactiveMongoRepository<Rank, UUID> {

    Flux<Rank> findByOwnerOrderByGrantedAtDesc(UUID owner);

    Mono<Void> deleteByRankType(String rankType);
}
