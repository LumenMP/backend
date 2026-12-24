package dev.lumenmp.backend;

import dev.lumenmp.backend.profile.ProfileService;
import dev.lumenmp.backend.rank.RankRepository;
import dev.lumenmp.backend.security.Scope;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EventTests extends ApiTests {

    @Autowired
    private ProfileService profileService;

    @Autowired
    private RankRepository rankRepository;

    @Autowired
    private RedisConnectionFactory connectionFactory;

    private final BlockingQueue<String> events = new LinkedBlockingQueue<>();

    @Test
    void publishesProfileChanges() throws Exception {
        this.key = this.key(Scope.PROFILES_WRITE);
        final UUID id = UUID.randomUUID();
        final var container = this.listen();
        try {
            final String name = "e" + id.toString().substring(0, 8);
            this.ok(this.send("POST", "/api/profiles", "{\"uniqueId\":\"%s\",\"name\":\"%s\"}".formatted(id, name)));
            assertEquals("events:profile.changed " + id, this.events.poll(5, TimeUnit.SECONDS));

            this.profileService
                    .saveProfile(this.profileService.findProfileById(id).block())
                    .block();
            assertEquals("events:profile.changed " + id, this.events.poll(5, TimeUnit.SECONDS));
        } finally {
            container.destroy();
        }
    }

    @Test
    void publishesOnlyActualPlayerChanges() throws Exception {
        this.key = this.key(Scope.SERVERS_WRITE);
        final String name = "e" + UUID.randomUUID().toString().substring(0, 8);
        final String path = "/api/servers/" + name;
        final String body = "{\"type\":\"lobby\",\"host\":\"localhost\",\"port\":1,\"players\":[%s]}";
        final String first = "\"" + UUID.randomUUID() + "\"";
        final String second = "\"" + UUID.randomUUID() + "\"";
        this.ok(this.send("PUT", path, body.formatted("")));
        final var container = this.listen();
        try {
            this.ok(this.send("PUT", path, body.formatted(first + "," + second)));
            assertEquals("events:server-players.changed " + name, this.events.poll(5, TimeUnit.SECONDS));

            this.ok(this.send("PUT", path, body.formatted(second + "," + first)));
            assertNull(this.events.poll(500, TimeUnit.MILLISECONDS));

            this.ok(this.send("PUT", path, body.formatted(first)));
            assertEquals("events:server-players.changed " + name, this.events.poll(5, TimeUnit.SECONDS));

            this.ok(this.send("DELETE", path, null));
            assertEquals("events:servers.changed " + name, this.events.poll(5, TimeUnit.SECONDS));
            assertEquals("events:server-players.changed " + name, this.events.poll(5, TimeUnit.SECONDS));
        } finally {
            container.destroy();
        }
    }

    @Test
    void publishesOnlyActualServerChanges() throws Exception {
        this.key = this.key(Scope.SERVERS_WRITE);
        final String name = "e" + UUID.randomUUID().toString().substring(0, 8);
        final String path = "/api/servers/" + name;
        final String body = "{\"type\":\"lobby\",\"host\":\"localhost\",\"port\":%d}";
        final var container = this.listen();
        try {
            this.ok(this.send("PUT", path, body.formatted(1)));
            assertEquals("events:servers.changed " + name, this.events.poll(5, TimeUnit.SECONDS));

            this.ok(this.send("PUT", path, body.formatted(1)));
            assertNull(this.events.poll(500, TimeUnit.MILLISECONDS));

            this.ok(this.send("PUT", path, body.formatted(2)));
            assertEquals("events:servers.changed " + name, this.events.poll(5, TimeUnit.SECONDS));

            this.ok(this.send("DELETE", path, null));
            assertEquals("events:servers.changed " + name, this.events.poll(5, TimeUnit.SECONDS));
        } finally {
            container.destroy();
        }
    }

    @Test
    void publishesRankAndRankTypeChanges() throws Exception {
        this.key = this.key(Scope.RANKS_WRITE, Scope.RANK_TYPES_WRITE);
        final UUID owner = UUID.randomUUID();
        final String type = "e" + owner.toString().substring(0, 8);
        this.profileService.createProfile(owner, type).block();
        this.ok(this.send("POST", "/api/rank-types", typeJson(type, 1)));

        final var container = this.listen();
        try {
            this.ok(this.send("POST", "/api/ranks", "{\"owner\":\"%s\",\"rankType\":\"%s\"}".formatted(owner, type)));
            assertEquals("events:ranks.changed " + owner, this.events.poll(5, TimeUnit.SECONDS));

            this.ok(this.send("PUT", "/api/rank-types", typeJson(type, 2)));
            assertEquals("events:rank-type.changed " + type, this.events.poll(5, TimeUnit.SECONDS));

            final UUID rank =
                    this.rankRepository.findByOwnerOrderByGrantedAtDesc(owner).blockFirst().getId();
            this.ok(this.send("DELETE", "/api/ranks/" + rank, null));
            assertEquals("events:ranks.changed " + owner, this.events.poll(5, TimeUnit.SECONDS));

            this.ok(this.send("DELETE", "/api/rank-types/" + type, null));
            assertEquals("events:rank-type.deleted " + type, this.events.poll(5, TimeUnit.SECONDS));
        } finally {
            container.destroy();
        }
    }

    private RedisMessageListenerContainer listen() throws Exception {
        final var container = new RedisMessageListenerContainer();
        container.setConnectionFactory(this.connectionFactory);
        container.addMessageListener(
                (message, _) -> this.events.add(new String(message.getChannel()) + " " + new String(message.getBody())),
                new PatternTopic("events:*"));
        container.afterPropertiesSet();
        container.start();
        return container;
    }

    private static String typeJson(final String id, final int weight) {
        return "{\"id\":\"%s\",\"weight\":%d,\"unlimitedHostingTickets\":false,\"visible\":true,\"staff\":false}"
                .formatted(id, weight);
    }
}
