package dev.lumenmp.backend;

import com.jayway.jsonpath.JsonPath;
import dev.lumenmp.backend.profile.Profile;
import dev.lumenmp.backend.profile.ProfileService;
import dev.lumenmp.backend.security.Scope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;

import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiscordLinkTests extends ApiTests {

    @Autowired
    private ProfileService profileService;

    @Autowired
    private ReactiveStringRedisTemplate redis;

    @BeforeEach
    void setUp() {
        this.key = this.key(Scope.PROFILES_WRITE, Scope.DISCORD_LINKS_WRITE);
    }

    @Test
    void linksAProfileOnceWithACode() throws Exception {
        final UUID id = this.createProfile();
        this.profileService.findProfileById(id).block();
        final String code = this.createCode(id);

        this.ok(this.link(code.toLowerCase(), "90351110224678901"));

        assertEquals("90351110224678901", this.profileService.findProfileById(id).block().getDiscordId());
        assertEquals(id, this.profileService.findProfileByDiscordId("90351110224678901").block().getId());
        this.fails(404, "DISCORD_LINK_CODE_NOT_FOUND", this.link(code, "90351110224678902"));
    }

    @Test
    void keepsOnlyTheLatestCodeOfAProfile() throws Exception {
        final UUID id = this.createProfile();
        final String otherProfileCode = this.createCode(this.createProfile());
        final String first = this.createCode(id);
        final String second = this.createCode(id);
        final String latest = this.createCode(id);

        this.fails(404, "DISCORD_LINK_CODE_NOT_FOUND", this.link(first, "90351110224678906"));
        this.ok(this.link(latest, "90351110224678906"));
        this.fails(404, "DISCORD_LINK_CODE_NOT_FOUND", this.link(second, "90351110224678907"));
        this.ok(this.link(otherProfileCode, "90351110224678907"));
    }

    @Test
    void expiresCodes() throws Exception {
        final String code = this.createCode(this.createProfile());

        final Duration remaining = this.redis.getExpire("discord-link-codes:" + code).block();

        assertTrue(remaining.isPositive() && remaining.compareTo(Duration.ofMinutes(10)) <= 0, remaining.toString());
    }

    @Test
    void keepsTheCodeWhenTheDiscordIdIsInvalid() throws Exception {
        final String code = this.createCode(this.createProfile());

        this.fails(400, "INVALID_DISCORD_ID", this.link(code, "123"));
        this.fails(400, "INVALID_DISCORD_ID", this.send("POST", "/api/profiles/discord/link", "{\"code\":\"" + code + "\"}"));

        this.ok(this.link(code, "90351110224678903"));
    }

    @Test
    void rejectsADiscordAccountLinkedToAnotherProfile() throws Exception {
        final UUID second = this.createProfile();
        this.ok(this.link(this.createCode(this.createProfile()), "90351110224678904"));

        this.fails(409, "DISCORD_ID_ALREADY_USED", this.link(this.createCode(second), "90351110224678904"));
        assertNull(this.profileService.findProfileById(second).block().getDiscordId());
    }

    @Test
    void rejectsUnknownProfilesAndCodes() throws Exception {
        this.fails(404, "PROFILE_NOT_FOUND",
                this.send("POST", "/api/profiles/" + UUID.randomUUID() + "/discord-link-codes", null));
        this.fails(404, "DISCORD_LINK_CODE_NOT_FOUND", this.link("UNKNOWN0", "90351110224678905"));
    }

    @Test
    void separatesCodeCreationFromLinking() throws Exception {
        final UUID id = this.createProfile();

        this.key = this.key(Scope.PROFILES_READ, Scope.PROFILES_WRITE);
        final String code = this.createCode(id);
        assertEquals(403, this.link(code, "90351110224678905").statusCode());

        this.key = this.key(Scope.DISCORD_LINKS_WRITE);
        assertEquals(403, this.send("POST", "/api/profiles/" + id + "/discord-link-codes", null).statusCode());
        assertEquals(403, this.send("PUT", "/api/profiles", "{}").statusCode());
        this.ok(this.link(code, "90351110224678905"));
    }

    @Test
    void unlinksProfilesWithoutTouchingOtherFields() throws Exception {
        final UUID first = this.createProfile();
        final UUID second = this.createProfile();
        this.ok(this.link(this.createCode(first), "90351110224678908"));
        this.ok(this.link(this.createCode(second), "90351110224678909"));
        final Profile profile = this.profileService.findProfileById(first).block();
        profile.setCoins(42);
        this.profileService.saveProfile(profile).block();

        this.ok(this.unlink(first));
        this.ok(this.unlink(second));
        this.ok(this.unlink(second));

        assertNull(this.profileService.findProfileById(first).block().getDiscordId());
        assertNull(this.profileService.findProfileById(second).block().getDiscordId());
        assertEquals(42, this.profileService.findProfileById(first).block().getCoins());
        this.ok(this.link(this.createCode(second), "90351110224678908"));
    }

    @Test
    void rejectsUnlinkingWithoutProfileOrWriteScope() throws Exception {
        this.fails(404, "PROFILE_NOT_FOUND", this.unlink(UUID.randomUUID()));

        final UUID id = this.createProfile();
        this.key = this.key(Scope.PROFILES_READ, Scope.DISCORD_LINKS_WRITE);
        assertEquals(403, this.unlink(id).statusCode());
    }

    private HttpResponse<String> unlink(final UUID id) throws Exception {
        return this.send("DELETE", "/api/profiles/" + id + "/discord", null);
    }

    private UUID createProfile() {
        final UUID id = UUID.randomUUID();
        this.profileService.createProfile(id, "d" + id.toString().substring(0, 8)).block();
        return id;
    }

    private String createCode(final UUID id) throws Exception {
        return JsonPath.read(this.ok(this.send("POST", "/api/profiles/" + id + "/discord-link-codes", null)), "$.code");
    }

    private HttpResponse<String> link(final String code, final String discordId) throws Exception {
        return this.send("POST", "/api/profiles/discord/link",
                "{\"code\":\"%s\",\"discordId\":\"%s\"}".formatted(code, discordId));
    }
}
