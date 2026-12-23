package dev.lumenmp.backend.rank;

import dev.lumenmp.backend.rank.request.RankGrantRequest;
import dev.lumenmp.backend.rank.type.RankType;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RestController
@RequestMapping("/api/ranks")
@RequiredArgsConstructor
public final class RankController {

    private final RankService rankService;

    @PostMapping
    public Mono<Rank> grantRank(final @RequestBody RankGrantRequest request) {
        return this.rankService.grantRank(request);
    }

    @DeleteMapping("/{id}")
    public Mono<Void> revokeRank(final @PathVariable UUID id) {
        return this.rankService.revokeRank(id);
    }

    @GetMapping("/{id}")
    public Mono<Rank> findRank(final @PathVariable UUID id) {
        return this.rankService.findRankById(id);
    }

    @GetMapping("/owner/{owner}")
    public Flux<Rank> findRanks(final @PathVariable UUID owner) {
        return this.rankService.findRanksByOwner(owner);
    }

    @GetMapping("/owner/{owner}/active")
    public Flux<Rank> findActiveRanks(final @PathVariable UUID owner) {
        return this.rankService.findActiveRanksByOwner(owner);
    }

    @GetMapping("/owner/{owner}/primary")
    public Mono<RankType> findPrimaryRankType(final @PathVariable UUID owner) {
        return this.rankService.findPrimaryRankTypeByOwner(owner);
    }
}
