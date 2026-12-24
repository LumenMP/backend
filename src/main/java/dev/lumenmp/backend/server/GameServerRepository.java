package dev.lumenmp.backend.server;

import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.connection.RedisHashCommands.HashFieldSetOption;
import org.springframework.data.redis.core.ReactiveHashOperations;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.types.Expiration;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Repository
public class GameServerRepository {

    private static final String KEY = "servers";
    private static final String PLAYERS_KEY = "server-players";

    private final ReactiveHashOperations<String, String, GameServer> servers;
    private final ReactiveHashOperations<String, String, UUID[]> players;

    public GameServerRepository(final ReactiveRedisConnectionFactory connectionFactory) {
        this.servers = hashOperations(connectionFactory, GameServer.class);
        this.players = hashOperations(connectionFactory, UUID[].class);
    }

    private static <T> ReactiveHashOperations<String, String, T> hashOperations(
            final ReactiveRedisConnectionFactory connectionFactory, final Class<T> type) {
        final var context = RedisSerializationContext.<String, T>newSerializationContext(RedisSerializer.string())
                .hashValue(new JacksonJsonRedisSerializer<>(type))
                .build();
        return new ReactiveRedisTemplate<>(connectionFactory, context).opsForHash();
    }

    public Mono<GameServer> save(final GameServer server, final Duration ttl) {
        return this.servers
                .putAndExpire(KEY, Map.of(server.name(), server), HashFieldSetOption.upsert(), Expiration.from(ttl))
                .thenReturn(server);
    }

    public Mono<GameServer> findByName(final String name) {
        return this.servers.get(KEY, name);
    }

    public Mono<Boolean> deleteByName(final String name) {
        return this.players
                .remove(PLAYERS_KEY, name)
                .then(this.servers.remove(KEY, name))
                .map(removed -> removed > 0);
    }

    public Mono<Void> savePlayers(final String name, final Set<UUID> players, final Duration ttl) {
        return this.players
                .putAndExpire(
                        PLAYERS_KEY,
                        Map.of(name, players.toArray(UUID[]::new)),
                        HashFieldSetOption.upsert(),
                        Expiration.from(ttl))
                .then();
    }

    public Mono<GameServer> findByPlayer(final UUID player) {
        return this.players
                .entries(PLAYERS_KEY)
                .filter(entry -> List.of(entry.getValue()).contains(player))
                .concatMap(entry -> this.findByName(entry.getKey()))
                .next();
    }

    public Flux<UUID> findPlayersByName(final String name) {
        return this.players.get(PLAYERS_KEY, name).flatMapMany(Flux::fromArray);
    }

    public Flux<GameServer> findAll() {
        return this.servers.values(KEY);
    }
}
