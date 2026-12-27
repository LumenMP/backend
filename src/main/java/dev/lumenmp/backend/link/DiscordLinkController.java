package dev.lumenmp.backend.link;

import dev.lumenmp.backend.link.request.DiscordLinkRequest;
import dev.lumenmp.backend.profile.Profile;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Tag(name = "Profils")
@RestController
@RequestMapping("/api/profiles")
@RequiredArgsConstructor
public final class DiscordLinkController {

    private final DiscordLinkService discordLinkService;

    @Operation(summary = "Crée un code de liaison Discord à usage unique, valable 10 minutes, pour un profil")
    @PostMapping("/{id}/discord-link-codes")
    public Mono<DiscordLinkCode> createLinkCode(final @PathVariable UUID id) {
        return this.discordLinkService.createLinkCode(id);
    }

    @Operation(summary = "Consomme un code de liaison et lie le compte Discord au profil associé")
    @PostMapping("/discord/link")
    public Mono<Profile> link(final @RequestBody DiscordLinkRequest request) {
        return this.discordLinkService.link(request.code(), request.discordId());
    }

    @Operation(summary = "Supprime la liaison entre un profil et son compte Discord")
    @DeleteMapping("/{id}/discord")
    public Mono<Profile> unlink(final @PathVariable UUID id) {
        return this.discordLinkService.unlink(id);
    }
}
