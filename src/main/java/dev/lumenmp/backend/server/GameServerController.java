package dev.lumenmp.backend.server;

import dev.lumenmp.backend.server.request.GameServerHeartbeatRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Set;
import java.util.UUID;

@Tag(name = "Serveurs", description = "Gestion des serveurs de jeu et de leurs joueurs")
@RestController
@RequestMapping("/api/servers")
@RequiredArgsConstructor
public final class GameServerController {

    private final GameServerService gameServerService;

    @Operation(summary = "Enregistre un serveur ou le maintient actif, il expire après 15 secondes sans nouvel appel")
    @PutMapping("/{name}")
    public Mono<GameServer> heartbeat(
            final @PathVariable String name, final @RequestBody GameServerHeartbeatRequest request) {
        return this.gameServerService.heartbeat(
                new GameServer(name, request.type(), request.host(), request.port()), request.players());
    }

    @Operation(summary = "Retire un serveur via son nom")
    @DeleteMapping("/{name}")
    public Mono<Void> removeServer(final @PathVariable String name) {
        return this.gameServerService.removeServer(name);
    }

    @Operation(summary = "Renvoie tous les serveurs actifs, triés par nom")
    @GetMapping
    public Flux<GameServer> findServers() {
        return this.gameServerService.findServers();
    }

    @Operation(summary = "Renvoie les identifiants des joueurs connectés aux serveurs des types donnés")
    @GetMapping("/players")
    public Flux<UUID> findPlayersByType(final @RequestParam("type") Set<String> types) {
        return this.gameServerService.findPlayersByType(types);
    }

    @Operation(summary = "Renvoie le serveur sur lequel se trouve un joueur via son identifiant unique")
    @GetMapping("/players/{id}")
    public Mono<GameServer> findServerByPlayer(final @PathVariable UUID id) {
        return this.gameServerService.findServerByPlayer(id);
    }

    @Operation(summary = "Renvoie les identifiants des joueurs connectés à un serveur via son nom")
    @GetMapping("/{name}/players")
    public Flux<UUID> findPlayers(final @PathVariable String name) {
        return this.gameServerService.findPlayers(name);
    }
}
