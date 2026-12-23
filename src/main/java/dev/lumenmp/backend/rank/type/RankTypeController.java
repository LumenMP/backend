package dev.lumenmp.backend.rank.type;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/rank-types")
@RequiredArgsConstructor
public final class RankTypeController {

    private final RankTypeService rankTypeService;

    @PostMapping
    public Mono<RankType> createRankType(final @RequestBody RankType rankType) {
        return this.rankTypeService.createRankType(rankType);
    }

    @PutMapping
    public Mono<RankType> saveRankType(final @RequestBody RankType rankType) {
        return this.rankTypeService.saveRankType(rankType);
    }

    @DeleteMapping("/{id}")
    public Mono<Void> deleteRankType(final @PathVariable String id) {
        return this.rankTypeService.deleteRankType(id);
    }

    @GetMapping
    public Flux<RankType> findRankTypes() {
        return this.rankTypeService.findRankTypes();
    }

    @GetMapping("/{id}")
    public Mono<RankType> findRankType(final @PathVariable String id) {
        return this.rankTypeService.findRankTypeById(id);
    }
}
