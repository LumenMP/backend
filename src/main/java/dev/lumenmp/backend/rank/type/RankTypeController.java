package dev.lumenmp.backend.rank.type;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Tag(name = "Types de grade", description = "Gestion des types de grade")
@RestController
@RequestMapping("/api/rank-types")
@RequiredArgsConstructor
public final class RankTypeController {

    private final RankTypeService rankTypeService;

    @Operation(summary = "Crée un type de grade")
    @PostMapping
    public Mono<RankType> createRankType(final @RequestBody RankType rankType) {
        return this.rankTypeService.createRankType(rankType);
    }

    @Operation(summary = "Sauvegarde un type de grade existant")
    @PutMapping
    public Mono<RankType> saveRankType(final @RequestBody RankType rankType) {
        return this.rankTypeService.saveRankType(rankType);
    }

    @Operation(summary = "Supprime un type de grade et tous les grades associés")
    @DeleteMapping("/{id}")
    public Mono<Void> deleteRankType(final @PathVariable String id) {
        return this.rankTypeService.deleteRankType(id);
    }

    @Operation(summary = "Renvoie tous les types de grade, du poids le plus élevé au plus faible")
    @GetMapping
    public Flux<RankType> findRankTypes() {
        return this.rankTypeService.findRankTypes();
    }

    @Operation(summary = "Renvoie un type de grade via son identifiant")
    @GetMapping("/{id}")
    public Mono<RankType> findRankType(final @PathVariable String id) {
        return this.rankTypeService.findRankTypeById(id);
    }
}
