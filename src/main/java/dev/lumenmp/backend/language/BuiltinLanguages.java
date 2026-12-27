package dev.lumenmp.backend.language;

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
public final class BuiltinLanguages implements ApplicationRunner {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private static final List<Language> DEFAULTS = List.of(
            new Language("fr", "51269a067ee37e63635ca1e723b676f139dc2dbddff96bbfef99d8b35c996bc"),
            new Language("en", "4cac9774da1217248532ce147f7831f67a12fdcca1cf0cb4b3848de6bc94b4"));

    private final LanguageRepository languageRepository;

    @Override
    public void run(final ApplicationArguments args) throws Exception {
        Flux.fromIterable(DEFAULTS)
                .concatMap(language -> this.languageRepository
                        .insert(language)
                        .onErrorResume(DuplicateKeyException.class, _ -> Mono.empty()))
                .then()
                .block(TIMEOUT);
    }
}
