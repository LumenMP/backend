package dev.lumenmp.backend.rank;

import dev.lumenmp.backend.event.EventPublisher;
import dev.lumenmp.backend.event.EventType;
import dev.lumenmp.backend.exception.APIException;
import dev.lumenmp.backend.profile.ProfileService;
import dev.lumenmp.backend.rank.request.RankGrantRequest;
import dev.lumenmp.backend.rank.type.RankType;
import dev.lumenmp.backend.rank.type.RankTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RankService {

    private static final Duration MAX_DURATION = Duration.ofDays(36_500);

    private final RankRepository rankRepository;
    private final RankTypeService rankTypeService;
    private final ProfileService profileService;
    private final EventPublisher eventPublisher;

    public Mono<Rank> grantRank(final RankGrantRequest request) {
        if (request.owner() == null) {
            throw new APIException(APIException.ErrorCode.INVALID_PROFILE_ID);
        }

        if (request.rankType() == null) {
            throw new APIException(APIException.ErrorCode.INVALID_RANK_TYPE_ID);
        }

        final Duration duration = request.duration();
        if (duration != null && (!duration.isPositive() || duration.compareTo(MAX_DURATION) > 0)) {
            throw new APIException(APIException.ErrorCode.INVALID_RANK_DURATION);
        }

        return this.profileService
                .hasProfile(request.owner())
                .flatMap(exists -> exists
                        ? this.rankTypeService.requireRankType(request.rankType())
                        : Mono.error(new APIException(APIException.ErrorCode.PROFILE_NOT_FOUND)))
                .flatMap(rankType -> this.rankRepository.insert(new Rank(
                        UUID.randomUUID(),
                        request.source(),
                        request.owner(),
                        rankType.getId(),
                        duration,
                        Instant.now())))
                .flatMap(rank -> this.publishChange(rank).thenReturn(rank));
    }

    public Mono<Void> revokeRank(final UUID id) {
        return this.rankRepository
                .findById(id)
                .switchIfEmpty(Mono.error(() -> new APIException(APIException.ErrorCode.RANK_NOT_FOUND)))
                .flatMap(rank -> this.rankRepository.delete(rank).then(this.publishChange(rank)));
    }

    public Mono<Rank> findRankById(final UUID id) {
        return this.rankRepository.findById(id);
    }

    public Flux<Rank> findRanksByOwner(final UUID owner) {
        return this.rankRepository.findByOwnerOrderByGrantedAtDesc(owner);
    }

    public Flux<Rank> findActiveRanksByOwner(final UUID owner) {
        return this.findRanksByOwner(owner).filter(rank -> !rank.expired(Instant.now()));
    }

    public Mono<RankType> findPrimaryRankTypeByOwner(final UUID owner) {
        return this.findActiveRanksByOwner(owner)
                .map(Rank::getRankType)
                .distinct()
                .flatMap(this.rankTypeService::findRankTypeById)
                .collectList()
                .flatMap(rankTypes -> rankTypes.stream()
                        .max(Comparator.comparingInt(RankType::getWeight))
                        .map(Mono::just)
                        .orElseGet(() -> this.rankTypeService.requireRankType(RankTypeService.DEFAULT_ID)));
    }

    private Mono<Void> publishChange(final Rank rank) {
        return this.eventPublisher.publish(
                EventType.RANKS_CHANGED, rank.getOwner().toString());
    }
}
