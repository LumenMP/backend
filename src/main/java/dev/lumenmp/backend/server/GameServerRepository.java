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
import java.util.Map;

@Repository
public class GameServerRepository {

    private static final String KEY = "servers";

    private final ReactiveHashOperations<String, String, GameServer> servers;

    public GameServerRepository(final ReactiveRedisConnectionFactory connectionFactory) {
        final var context = RedisSerializationContext.<String, GameServer>newSerializationContext(
                        RedisSerializer.string())
                .hashValue(new JacksonJsonRedisSerializer<>(GameServer.class))
                .build();
        this.servers = new ReactiveRedisTemplate<>(connectionFactory, context).opsForHash();
    }

    public Mono<GameServer> save(final GameServer server, final Duration ttl) {
        return this.servers
                .putAndExpire(KEY, Map.of(server.name(), server), HashFieldSetOption.upsert(), Expiration.from(ttl))
                .thenReturn(server);
    }

    public Mono<Void> deleteByName(final String name) {
        return this.servers.remove(KEY, name).then();
    }

    public Flux<GameServer> findAll() {
        return this.servers.values(KEY);
    }
}
