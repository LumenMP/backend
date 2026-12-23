package dev.lumenmp.backend;

import dev.lumenmp.backend.security.ApiKeyRepository;
import dev.lumenmp.backend.security.ApiKeyService;
import dev.lumenmp.backend.security.Scope;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiKeySecurityTests {

    private final HttpClient client = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private ApiKeyService apiKeyService;

    @Autowired
    private ApiKeyRepository apiKeyRepository;

    @Test
    void rejectsMissingAndUnknownKeys() throws Exception {
        final String path = "/api/profiles/" + UUID.randomUUID();
        assertEquals(401, this.send("GET", path, null, null).statusCode());
        assertEquals(401, this.send("GET", path, "lmp_unknown", null).statusCode());
    }

    @Test
    void writeKeyCreatesAndReadKeyReads() throws Exception {
        final UUID id = UUID.randomUUID();
        final String body = "{\"uniqueId\":\"%s\",\"name\":\"Steve\"}".formatted(id);

        final var created = this.send("POST", "/api/profiles", this.key(Scope.PROFILES_WRITE), body);
        assertEquals(200, created.statusCode(), created.body());

        final var found = this.send("GET", "/api/profiles/" + id, this.key(Scope.PROFILES_READ), null);
        assertEquals(200, found.statusCode(), found.body());
        assertTrue(found.body().contains("Steve"), found.body());

        final var byName = this.send("GET", "/api/profiles/name/steve", this.key(Scope.PROFILES_READ), null);
        assertEquals(200, byName.statusCode(), byName.body());
        assertTrue(byName.body().contains(id.toString()), byName.body());
    }

    @Test
    void enforcesScopes() throws Exception {
        final String read = this.key(Scope.PROFILES_READ);
        final String write = this.key(Scope.PROFILES_WRITE);
        final String path = "/api/profiles/" + UUID.randomUUID();

        assertEquals(403, this.send("POST", "/api/profiles", read, "{}").statusCode());
        assertEquals(403, this.send("PUT", "/api/profiles", read, "{}").statusCode());
        assertEquals(403, this.send("GET", path, write, null).statusCode());
        assertEquals(403, this.send("GET", "/actuator/metrics", read, null).statusCode());
        assertEquals(403, this.send("GET", "/unmapped", read, null).statusCode());
    }

    @Test
    void rejectsRevokedKeys() throws Exception {
        final var created =
                this.apiKeyService.createKey("test", Set.of(Scope.PROFILES_READ)).block();
        final String path = "/api/profiles/" + UUID.randomUUID();
        assertEquals(200, this.send("GET", path, created.key(), null).statusCode());

        this.apiKeyService.revokeKey(created.id()).block();
        assertEquals(401, this.send("GET", path, created.key(), null).statusCode());
    }

    @Test
    void storesOnlyTheHash() {
        final var created =
                this.apiKeyService.createKey("test", Set.of(Scope.PROFILES_READ)).block();
        final var stored = this.apiKeyRepository.findById(created.id()).block();
        assertFalse(stored.toString().contains(created.key()));
    }

    @Test
    void keepsHealthPublicAndErrorStatuses() throws Exception {
        assertEquals(200, this.send("GET", "/actuator/health", null, null).statusCode());
        assertEquals(400, this.send("GET", "/api/profiles/not-a-uuid", this.key(Scope.PROFILES_READ), null).statusCode());
    }

    private String key(final Scope scope) {
        return this.apiKeyService.createKey("test", Set.of(scope)).block().key();
    }

    private HttpResponse<String> send(final String method, final String path, final String key, final String body)
            throws Exception {
        final var request = HttpRequest.newBuilder(URI.create("http://localhost:" + this.port + path))
                .header("Content-Type", "application/json")
                .method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        if (key != null) {
            request.header("Authorization", "Bearer " + key);
        }
        return this.client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
