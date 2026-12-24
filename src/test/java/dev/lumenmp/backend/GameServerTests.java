package dev.lumenmp.backend;

import dev.lumenmp.backend.security.Scope;
import dev.lumenmp.backend.server.GameServer;
import dev.lumenmp.backend.server.GameServerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameServerTests extends ApiTests {

    @Autowired
    private GameServerRepository gameServerRepository;

    @Autowired
    private ReactiveStringRedisTemplate redis;

    private String name;

    @BeforeEach
    void setUp() {
        this.key = this.key(Scope.SERVERS_READ, Scope.SERVERS_WRITE);
        this.name = "s" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    void registersUpdatesAndRemovesServers() throws Exception {
        this.ok(this.send("PUT", this.path(), json("lobby", "10.0.0.1", 25565)));
        assertTrue(this.list().contains(this.expected("10.0.0.1", 25565)), this.list());

        this.ok(this.send("PUT", this.path(), json("lobby", "10.0.0.2", 25566)));
        assertTrue(this.list().contains(this.expected("10.0.0.2", 25566)), this.list());
        assertFalse(this.list().contains(this.expected("10.0.0.1", 25565)), this.list());

        this.ok(this.send("DELETE", this.path(), null));
        assertFalse(this.list().contains(this.name), this.list());
        this.ok(this.send("DELETE", this.path(), null));
    }

    @Test
    void heartbeatRenewsTheExpiration() throws Exception {
        this.gameServerRepository.save(this.server(), Duration.ofSeconds(2)).block();
        this.ok(this.send("PUT", this.path(), json("lobby", "10.0.0.1", 25565)));

        final var expirations = this.redis.opsForHash().getTimeToLive("servers", List.of(this.name)).block();
        final Duration ttl = expirations.ttlOf(this.name);
        assertTrue(ttl.compareTo(Duration.ofSeconds(10)) > 0 && ttl.compareTo(Duration.ofSeconds(15)) <= 0, "" + ttl);
    }

    @Test
    void dropsOnlyServersWithoutHeartbeat() throws Exception {
        final String other = this.name + "-other";
        this.ok(this.send("PUT", "/api/servers/" + other, json("lobby", "10.0.0.1", 25565)));
        this.gameServerRepository.save(this.server(), Duration.ofMillis(200)).block();

        Thread.sleep(500);

        final String all = this.list();
        assertFalse(all.contains("\"" + this.name + "\""), all);
        assertTrue(all.contains("\"" + other + "\""), all);
    }

    @Test
    void listsThePlayersOfAServer() throws Exception {
        final UUID player = UUID.randomUUID();
        final String players = this.path() + "/players";
        final String body = json("lobby", "10.0.0.1", 25565);
        assertEquals("[]", this.ok(this.send("GET", players, null)));

        this.ok(this.send("PUT", this.path(), body.replace("}", ",\"players\":[\"" + player + "\"]}")));
        assertEquals("[\"" + player + "\"]", this.ok(this.send("GET", players, null)));
        assertFalse(this.list().contains(player.toString()));
        final var expirations = this.redis.opsForHash().getTimeToLive("server-players", List.of(this.name)).block();
        assertTrue(expirations.ttlOf(this.name).isPositive());

        this.ok(this.send("PUT", this.path(), body));
        assertEquals("[]", this.ok(this.send("GET", players, null)));

        this.ok(this.send("PUT", this.path(), body.replace("}", ",\"players\":[\"" + player + "\"]}")));
        this.ok(this.send("DELETE", this.path(), null));
        assertEquals("[]", this.ok(this.send("GET", players, null)));
    }

    @Test
    void listsThePlayersOfServerTypes() throws Exception {
        final String suffix = UUID.randomUUID().toString().substring(0, 8);
        final String first = UUID.randomUUID().toString();
        final String second = UUID.randomUUID().toString();
        final String third = UUID.randomUUID().toString();
        this.register("a1-" + suffix, "a" + suffix, first);
        this.register("a2-" + suffix, "a" + suffix, second);
        this.register("b1-" + suffix, "b" + suffix, second);
        this.register("c1-" + suffix, "c" + suffix, third);

        final String one = this.ok(this.send("GET", "/api/servers/players?type=b" + suffix, null));
        assertEquals("[\"" + second + "\"]", one);

        final String several = this.ok(
                this.send("GET", "/api/servers/players?type=a%s&type=b%s".formatted(suffix, suffix), null));
        assertTrue(several.contains(first) && !several.contains(third), several);
        assertEquals(several.indexOf(second), several.lastIndexOf(second), several);
        assertTrue(several.contains(second), several);

        assertEquals("[]", this.ok(this.send("GET", "/api/servers/players?type=unknown", null)));
        assertEquals(400, this.send("GET", "/api/servers/players", null).statusCode());
    }

    @Test
    void findsTheServerOfAPlayer() throws Exception {
        final String player = UUID.randomUUID().toString();
        final String path = "/api/servers/players/" + player;
        assertEquals("", this.ok(this.send("GET", path, null)));

        this.register(this.name, "lobby", player);
        assertEquals(this.expected("10.0.0.1", 25565), this.ok(this.send("GET", path, null)));

        this.ok(this.send("DELETE", this.path(), null));
        assertEquals("", this.ok(this.send("GET", path, null)));
        assertEquals(400, this.send("GET", "/api/servers/players/not-a-uuid", null).statusCode());
    }

    private void register(final String name, final String type, final String player) throws Exception {
        final String body = json(type, "10.0.0.1", 25565).replace("}", ",\"players\":[\"" + player + "\"]}");
        this.ok(this.send("PUT", "/api/servers/" + name, body));
    }

    @Test
    void rejectsInvalidServers() throws Exception {
        final String valid = json("lobby", "10.0.0.1", 25565);
        this.fails(400, "INVALID_SERVER_NAME", this.send("PUT", "/api/servers/Not.Valid", valid));
        this.fails(400, "INVALID_SERVER_TYPE", this.send("PUT", this.path(), json("Not Valid", "10.0.0.1", 25565)));
        this.fails(400, "INVALID_SERVER_TYPE", this.send("PUT", this.path(), valid.replace("\"lobby\"", "null")));
        this.fails(400, "INVALID_SERVER_HOST", this.send("PUT", this.path(), json("lobby", "", 25565)));
        this.fails(400, "INVALID_SERVER_HOST", this.send("PUT", this.path(), valid.replace("\"10.0.0.1\"", "null")));
        this.fails(400, "INVALID_SERVER_PORT", this.send("PUT", this.path(), json("lobby", "10.0.0.1", 0)));
        this.fails(400, "INVALID_SERVER_PORT", this.send("PUT", this.path(), json("lobby", "10.0.0.1", 65_536)));
    }

    @Test
    void enforcesScopes() throws Exception {
        this.key = this.key(Scope.SERVERS_READ);
        assertEquals(403, this.send("PUT", this.path(), "{}").statusCode());
        assertEquals(403, this.send("DELETE", this.path(), null).statusCode());
        this.key = this.key(Scope.SERVERS_WRITE);
        assertEquals(403, this.send("GET", "/api/servers", null).statusCode());
    }

    private String list() throws Exception {
        return this.ok(this.send("GET", "/api/servers", null));
    }

    private String path() {
        return "/api/servers/" + this.name;
    }

    private GameServer server() {
        return new GameServer(this.name, "lobby", "10.0.0.1", 25565);
    }

    private String expected(final String host, final int port) {
        return "{\"name\":\"%s\",\"type\":\"lobby\",\"host\":\"%s\",\"port\":%d}".formatted(this.name, host, port);
    }

    private static String json(final String type, final String host, final int port) {
        return "{\"type\":\"%s\",\"host\":\"%s\",\"port\":%d}".formatted(type, host, port);
    }
}
