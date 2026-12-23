package dev.lumenmp.backend;

import dev.lumenmp.backend.security.ApiKeyService;
import dev.lumenmp.backend.security.Scope;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
abstract class ApiTests {

    private final HttpClient client = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    private int port;

    @Autowired
    protected ApiKeyService apiKeyService;

    /** Sent by the send method that takes no key. */
    protected String key;

    protected String key(final Scope... scopes) {
        return this.apiKeyService.createKey("test", Set.of(scopes)).block().key();
    }

    protected String ok(final HttpResponse<String> response) {
        assertEquals(200, response.statusCode(), response.body());
        return response.body();
    }

    protected void fails(final int status, final String code, final HttpResponse<String> response) {
        assertEquals(status, response.statusCode(), response.body());
        assertTrue(response.body().contains("\"" + code + "\""), response.body());
        assertFalse(response.body().contains("\"message\":null"), response.body());
    }

    protected HttpResponse<String> send(final String method, final String path, final String body) throws Exception {
        return this.send(method, path, this.key, body);
    }

    protected HttpResponse<String> send(final String method, final String path, final String key, final String body)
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
