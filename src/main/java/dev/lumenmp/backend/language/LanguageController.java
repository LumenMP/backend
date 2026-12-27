package dev.lumenmp.backend.language;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Tag(name = "Langues", description = "Gestion des langues disponibles")
@RestController
@RequestMapping("/api/languages")
@RequiredArgsConstructor
public final class LanguageController {

    private final LanguageService languageService;

    @Operation(summary = "Ajoute une langue disponible")
    @PostMapping
    public Mono<Language> createLanguage(final @RequestBody Language language) {
        return this.languageService.createLanguage(language);
    }

    @Operation(summary = "Renvoie toutes les langues disponibles, triées par identifiant")
    @GetMapping
    public Flux<Language> findLanguages() {
        return this.languageService.findLanguages();
    }
}
