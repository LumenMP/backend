package dev.lumenmp.backend.rank;

import dev.lumenmp.backend.rank.request.RankGrantRequest;
import dev.lumenmp.backend.rank.type.RankType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Tag(name = "Grades", description = "Gestion des grades des joueurs")
@RestController
@RequestMapping("/api/ranks")
@RequiredArgsConstructor
public final class RankController {

    private final RankService rankService;

    @Operation(summary = "Attribue un grade à un joueur")
    @PostMapping
    public Mono<Rank> grantRank(final @RequestBody RankGrantRequest request) {
        return this.rankService.grantRank(request);
    }

    @Operation(summary = "Révoque un grade via son identifiant unique")
    @DeleteMapping("/{id}")
    public Mono<Void> revokeRank(final @PathVariable UUID id) {
        return this.rankService.revokeRank(id);
    }

    @Operation(summary = "Renvoie un grade via son identifiant unique")
    @GetMapping("/{id}")
    public Mono<Rank> findRank(final @PathVariable UUID id) {
        return this.rankService.findRankById(id);
    }

    @Operation(summary = "Renvoie tous les grades d'un joueur, y compris expirés, du plus récent au plus ancien")
    @GetMapping("/owner/{owner}")
    public Flux<Rank> findRanks(final @PathVariable UUID owner) {
        return this.rankService.findRanksByOwner(owner);
    }

    @Operation(summary = "Renvoie les grades non expirés d'un joueur, du plus récent au plus ancien")
    @GetMapping("/owner/{owner}/active")
    public Flux<Rank> findActiveRanks(final @PathVariable UUID owner) {
        return this.rankService.findActiveRanksByOwner(owner);
    }

    @Operation(
            summary = "Renvoie le type de grade actif au poids le plus élevé d'un joueur, ou le type par défaut s'il"
                    + " n'en a aucun")
    @GetMapping("/owner/{owner}/primary")
    public Mono<RankType> findPrimaryRankType(final @PathVariable UUID owner) {
        return this.rankService.findPrimaryRankTypeByOwner(owner);
    }
}
