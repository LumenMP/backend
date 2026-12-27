package dev.lumenmp.backend.profile;

import dev.lumenmp.backend.profile.request.LocaleUpdateRequest;
import dev.lumenmp.backend.profile.request.ProfileCreationRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Tag(name = "Profils", description = "Gestion des profils")
@RestController
@RequestMapping("/api/profiles")
@RequiredArgsConstructor
public final class ProfileController {

    private final ProfileService profileService;

    @Operation(summary = "Crée un profil via un identifiant unique et un nom")
    @PostMapping
    public Mono<Profile> createProfile(final @RequestBody ProfileCreationRequest request) {
        return this.profileService.createProfile(request.uniqueId(), request.name());
    }

    @Operation(summary = "Sauvegarde un profil")
    @PutMapping
    public Mono<Profile> saveProfile(final @RequestBody Profile profile) {
        return this.profileService.saveProfile(profile);
    }

    @Operation(summary = "Change la langue d'un joueur")
    @PutMapping("/{id}/locale")
    public Mono<Profile> updateLocale(final @PathVariable UUID id, final @RequestBody LocaleUpdateRequest request) {
        return this.profileService.updateLocale(id, request.locale());
    }

    @Operation(summary = "Enregistre une connexion du joueur et met à jour sa date de dernière connexion")
    @PostMapping("/{id}/logins")
    public Mono<Profile> recordLogin(final @PathVariable UUID id) {
        return this.profileService.recordLogin(id);
    }

    @Operation(summary = "Renvoie le profil d'un joueur via son identifiant unique")
    @GetMapping("/{id}")
    public Mono<Profile> findProfile(final @PathVariable UUID id) {
        return this.profileService.findProfileById(id);
    }

    @Operation(summary = "Renvoie le profil d'un joueur via son nom")
    @GetMapping("/name/{name}")
    public Mono<Profile> findProfile(final @PathVariable String name) {
        return this.profileService.findProfileByName(name);
    }

    @Operation(summary = "Renvoie le profil d'un joueur via son identifiant Discord")
    @GetMapping("/discord/{discordId}")
    public Mono<Profile> findProfileByDiscordId(final @PathVariable String discordId) {
        return this.profileService.findProfileByDiscordId(discordId);
    }
}
