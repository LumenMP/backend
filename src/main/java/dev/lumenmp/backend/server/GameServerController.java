package dev.lumenmp.backend.server;

import dev.lumenmp.backend.server.request.GameServerHeartbeatRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/servers")
@RequiredArgsConstructor
public final class GameServerController {

    private final GameServerService gameServerService;

    @PutMapping("/{name}")
    public Mono<GameServer> heartbeat(
            final @PathVariable String name, final @RequestBody GameServerHeartbeatRequest request) {
        return this.gameServerService.heartbeat(
                new GameServer(name, request.type(), request.host(), request.port()), request.players());
    }

    @DeleteMapping("/{name}")
    public Mono<Void> removeServer(final @PathVariable String name) {
        return this.gameServerService.removeServer(name);
    }

    @GetMapping
    public Flux<GameServer> findServers() {
        return this.gameServerService.findServers();
    }

    @GetMapping("/players")
    public Flux<UUID> findPlayersByType(final @RequestParam("type") Set<String> types) {
        return this.gameServerService.findPlayersByType(types);
    }

    @GetMapping("/players/{id}")
    public Mono<GameServer> findServerByPlayer(final @PathVariable UUID id) {
        return this.gameServerService.findServerByPlayer(id);
    }

    @GetMapping("/{name}/players")
    public Flux<UUID> findPlayers(final @PathVariable String name) {
        return this.gameServerService.findPlayers(name);
    }
}
