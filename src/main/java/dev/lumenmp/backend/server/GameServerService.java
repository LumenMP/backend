package dev.lumenmp.backend.server;

import dev.lumenmp.backend.event.EventPublisher;
import dev.lumenmp.backend.event.EventType;
import dev.lumenmp.backend.exception.APIException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Comparator;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GameServerService {

    private static final Duration TTL = Duration.ofSeconds(15);

    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_-]{1,32}");
    private static final Pattern HOST_PATTERN = Pattern.compile("[A-Za-z0-9._:-]{1,253}");

    private static final int MAX_PORT = 65_535;

    private final GameServerRepository gameServerRepository;
    private final EventPublisher eventPublisher;

    private static void validate(final GameServer server) {
        if (!ID_PATTERN.matcher(server.name()).matches()) {
            throw new APIException(APIException.ErrorCode.INVALID_SERVER_NAME);
        }

        if (server.type() == null || !ID_PATTERN.matcher(server.type()).matches()) {
            throw new APIException(APIException.ErrorCode.INVALID_SERVER_TYPE);
        }

        if (server.host() == null || !HOST_PATTERN.matcher(server.host()).matches()) {
            throw new APIException(APIException.ErrorCode.INVALID_SERVER_HOST);
        }

        if (server.port() < 1 || server.port() > MAX_PORT) {
            throw new APIException(APIException.ErrorCode.INVALID_SERVER_PORT);
        }
    }

    public Mono<GameServer> heartbeat(final GameServer server, final Set<UUID> players) {
        validate(server);
        return this.gameServerRepository
                .findByName(server.name())
                .map(server::equals)
                .defaultIfEmpty(false)
                .flatMap(known -> this.gameServerRepository
                        .save(server, TTL)
                        .flatMap(saved ->
                                this.updatePlayers(saved.name(), players).thenReturn(saved))
                        .flatMap(saved -> known
                                ? Mono.just(saved)
                                : this.publishChange(saved.name()).thenReturn(saved)));
    }

    public Mono<Void> removeServer(final String name) {
        return this.gameServerRepository
                .deleteByName(name)
                .flatMap(removed ->
                        removed ? this.publishChange(name).then(this.publishPlayersChange(name)) : Mono.empty());
    }

    public Flux<GameServer> findServers() {
        return this.gameServerRepository.findAll().sort(Comparator.comparing(GameServer::name));
    }

    public Flux<UUID> findPlayers(final String name) {
        return this.gameServerRepository.findPlayersByName(name);
    }

    public Mono<GameServer> findServerByPlayer(final UUID player) {
        return this.gameServerRepository.findByPlayer(player);
    }

    public Flux<UUID> findPlayersByType(final Set<String> types) {
        return this.gameServerRepository
                .findAll()
                .filter(server -> types.contains(server.type()))
                .flatMap(server -> this.gameServerRepository.findPlayersByName(server.name()))
                .distinct();
    }

    private Mono<Void> updatePlayers(final String name, final Set<UUID> players) {
        return this.gameServerRepository
                .findPlayersByName(name)
                .collect(Collectors.toSet())
                .flatMap(previous -> this.gameServerRepository
                        .savePlayers(name, players, TTL)
                        .then(previous.equals(players) ? Mono.empty() : this.publishPlayersChange(name)));
    }

    private Mono<Void> publishPlayersChange(final String name) {
        return this.eventPublisher.publish(EventType.SERVER_PLAYERS_CHANGED, name);
    }

    private Mono<Void> publishChange(final String name) {
        return this.eventPublisher.publish(EventType.SERVERS_CHANGED, name);
    }
}
