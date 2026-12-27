package dev.lumenmp.backend;

import dev.lumenmp.backend.profile.Profile;
import dev.lumenmp.backend.profile.ProfileService;
import dev.lumenmp.backend.security.Scope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileTests extends ApiTests {

    @Autowired
    private ProfileService profileService;

    @BeforeEach
    void setUp() {
        this.key = this.key(Scope.PROFILES_WRITE);
    }

    @Test
    void rejectsAnIdAlreadyUsed() throws Exception {
        final UUID id = UUID.randomUUID();
        this.profileService.createProfile(id, name(id)).block();

        this.fails(409, "PROFILE_ID_ALREADY_USED", this.send("POST", "/api/profiles", createJson(id, "Someone")));
    }

    @Test
    void rejectsInvalidNames() throws Exception {
        final UUID id = UUID.randomUUID();
        this.profileService.createProfile(id, name(id)).block();

        for (final String name : new String[] {"ab", "a/b", "with space", "seventeen_letters"}) {
            this.fails(400, "INVALID_PROFILE_NAME",
                    this.send("POST", "/api/profiles", createJson(UUID.randomUUID(), name)));
            this.fails(400, "INVALID_PROFILE_NAME",
                    this.send("PUT", "/api/profiles", saveJson(id, "\"" + name + "\"")));
        }
        this.fails(400, "INVALID_PROFILE_NAME", this.send("PUT", "/api/profiles", saveJson(id, "null")));
    }

    @Test
    void renamesProfiles() throws Exception {
        final UUID id = UUID.randomUUID();
        this.profileService.createProfile(id, name(id)).block();

        assertNotNull(this.profileService.findProfileByName(name(id)).block());
        this.ok(this.send("PUT", "/api/profiles", saveJson(id, "\"r" + name(id) + "\"")));
        assertNull(this.profileService.findProfileByName(name(id)).block());
        assertNotNull(this.profileService.findProfileByName("r" + name(id)).block());
    }

    @Test
    void savesLocales() throws Exception {
        this.key = this.key(Scope.PROFILES_READ, Scope.PROFILES_WRITE);
        final UUID id = UUID.randomUUID();
        this.profileService.createProfile(id, name(id)).block();
        assertEquals(Locale.of("fr"), this.profileService.findProfileById(id).block().getLocale());

        final String json = saveJson(id, "\"" + name(id) + "\"").replace("}", ",\"locale\":\"en-US\"}");
        this.ok(this.send("PUT", "/api/profiles", json));

        for (int i = 0; i < 2; i++) {
            final String found = this.ok(this.send("GET", "/api/profiles/" + id, null));
            assertTrue(found.contains("\"locale\":\"en-US\""), found);
        }
    }

    @Test
    void savedProfileIsReadBackByIdAndName() {
        final UUID id = UUID.randomUUID();
        final String name = name(id);
        this.profileService.createProfile(id, name).block();
        final Profile profile = this.profileService.findProfileById(id).block();
        this.profileService.findProfileByName(name).block();

        profile.setCoins(42);
        this.profileService.saveProfile(profile).block();

        assertEquals(42, this.profileService.findProfileById(id).block().getCoins());
        assertEquals(42, this.profileService.findProfileByName(name).block().getCoins());
    }

    @Test
    void profileCreatedAfterAMissIsFound() {
        final UUID id = UUID.randomUUID();
        final String name = name(id);
        assertNull(this.profileService.findProfileById(id).block());
        assertNull(this.profileService.findProfileByName(name).block());

        this.profileService.createProfile(id, name).block();

        assertNotNull(this.profileService.findProfileById(id).block());
        assertNotNull(this.profileService.findProfileByName(name).block());
    }

    @Test
    void findsProfilesByDiscordId() throws Exception {
        this.key = this.key(Scope.PROFILES_READ, Scope.PROFILES_WRITE);
        final UUID id = UUID.randomUUID();
        this.profileService.createProfile(id, name(id)).block();
        final String path = "/api/profiles/discord/80351110224678912";
        assertEquals("", this.ok(this.send("GET", path, null)));

        this.ok(this.send("PUT", "/api/profiles", saveJson(id, "\"" + name(id) + "\"", "80351110224678912")));
        final String found = this.ok(this.send("GET", path, null));
        assertTrue(found.contains(id.toString()), found);
        assertTrue(found.contains("\"discordId\":\"80351110224678912\""), found);

        this.ok(this.send("PUT", "/api/profiles", saveJson(id, "\"" + name(id) + "\"")));
        assertEquals("", this.ok(this.send("GET", path, null)));
    }

    @Test
    void rejectsInvalidDiscordIds() throws Exception {
        final UUID id = UUID.randomUUID();
        for (final String discordId : new String[] {"", "123", "8035111022467891a", "803511102246789120000"}) {
            this.fails(400, "INVALID_DISCORD_ID",
                    this.send("PUT", "/api/profiles", saveJson(id, "\"" + name(id) + "\"", discordId)));
        }
    }

    @Test
    void distinguishesDiscordIdAndNameConflicts() throws Exception {
        final UUID first = UUID.randomUUID();
        final UUID second = UUID.randomUUID();
        this.ok(this.send("PUT", "/api/profiles", saveJson(first, "\"" + name(first) + "\"", "80351110224678913")));
        this.ok(this.send("PUT", "/api/profiles", saveJson(second, "\"" + name(second) + "\"", "80351110224678914")));

        this.fails(409, "DISCORD_ID_ALREADY_USED",
                this.send("PUT", "/api/profiles", saveJson(second, "\"" + name(second) + "\"", "80351110224678913")));
        this.fails(409, "PROFILE_NAME_ALREADY_USED",
                this.send("PUT", "/api/profiles", saveJson(second, "\"" + name(first) + "\"", "80351110224678914")));
    }

    private static String name(final UUID id) {
        return "c" + id.toString().substring(0, 8);
    }

    private static String createJson(final UUID id, final String name) {
        return "{\"uniqueId\":\"%s\",\"name\":\"%s\"}".formatted(id, name);
    }

    private static String saveJson(final UUID id, final String name) {
        return "{\"id\":\"%s\",\"name\":%s,\"hostingTickets\":0,\"coins\":0,\"createdAt\":\"2026-01-01T00:00:00Z\"}"
                .formatted(id, name);
    }

    private static String saveJson(final UUID id, final String name, final String discordId) {
        return saveJson(id, name).replace("}", ",\"discordId\":\"" + discordId + "\"}");
    }
}
