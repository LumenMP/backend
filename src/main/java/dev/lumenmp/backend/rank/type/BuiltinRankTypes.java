package dev.lumenmp.backend.rank.type;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

@Component
@RequiredArgsConstructor
public final class BuiltinRankTypes implements ApplicationRunner {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private static final List<RankType> DEFAULTS = List.of(
            new RankType(RankTypeService.DEFAULT_ID, 0, false, true, false),
            new RankType("admin", 1000, true, true, true));

    private final RankTypeRepository rankTypeRepository;

    @Override
    public void run(final ApplicationArguments args) throws Exception {
        Flux.fromIterable(DEFAULTS)
                .concatMap(rankType -> this.rankTypeRepository
                        .insert(rankType)
                        .onErrorResume(DuplicateKeyException.class, _ -> Mono.empty()))
                .then()
                .block(TIMEOUT);
    }
}
