package dev.lumenmp.backend;

import dev.lumenmp.backend.profile.NameEntry;
import dev.lumenmp.backend.profile.Profile;
import dev.lumenmp.backend.profile.ProfileRepository;
import dev.lumenmp.backend.profile.ProfileService;
import dev.lumenmp.backend.security.Scope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileTests extends ApiTests {

    @Autowired
    private ProfileService profileService;

    @Autowired
    private ProfileRepository profileRepository;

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
    void recordsEachNameOnceWithItsFirstUse() throws Exception {
        final UUID id = UUID.randomUUID();
        final String first = name(id);
        final String second = "r" + first;
        this.profileService.createProfile(id, first).block();
        final List<NameEntry> initial = this.nameHistory(id);
        assertEquals(List.of(first), names(initial));

        this.ok(this.send("PUT", "/api/profiles", saveJson(id, "\"" + second + "\"")));
        final List<NameEntry> renamed = this.nameHistory(id);
        assertEquals(List.of(first, second), names(renamed));
        assertEquals(initial.getFirst(), renamed.getFirst());

        this.ok(this.send("PUT", "/api/profiles", saveJson(id, "\"" + first + "\"")));
        assertEquals(renamed, this.nameHistory(id));
    }

    @Test
    void ignoresNameHistorySentByClients() throws Exception {
        final UUID id = UUID.randomUUID();
        this.profileService.createProfile(id, name(id)).block();
        final List<NameEntry> initial = this.nameHistory(id);

        for (final String history :
                new String[] {"null", "[]", "[{\"name\":\"Forged\",\"firstLogin\":\"2020-01-01T00:00:00Z\"}]"}) {
            final String json = saveJson(id, "\"" + name(id) + "\"");
            this.ok(this.send("PUT", "/api/profiles",
                    json.substring(0, json.length() - 1) + ",\"nameHistory\":" + history + "}"));
            assertEquals(initial, this.nameHistory(id));
        }
    }

    @Test
    void keepsThePreviousNameOfProfilesWithoutHistory() throws Exception {
        final UUID id = UUID.randomUUID();
        final Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
        final Profile legacy = new Profile(id, name(id));
        legacy.setCreatedAt(createdAt);
        legacy.setNameHistory(null);
        this.profileRepository.save(legacy).block();

        this.ok(this.send("PUT", "/api/profiles", saveJson(id, "\"r" + name(id) + "\"")));

        final List<NameEntry> history = this.nameHistory(id);
        assertEquals(List.of(name(id), "r" + name(id)), names(history));
        assertEquals(createdAt, history.getFirst().firstLogin());
    }

    @Test
    void exposesTheCurrentNameOfProfilesWithoutHistory() throws Exception {
        this.key = this.key(Scope.PROFILES_READ);
        final UUID id = UUID.randomUUID();
        final Profile legacy = new Profile(id, name(id));
        legacy.setCreatedAt(Instant.parse("2026-01-01T00:00:00Z"));
        legacy.setNameHistory(null);
        this.profileRepository.save(legacy).block();

        final String found = this.ok(this.send("GET", "/api/profiles/" + id, null));
        assertTrue(
                found.contains("\"nameHistory\":[{\"name\":\"" + name(id)
                        + "\",\"firstLogin\":\"2026-01-01T00:00:00Z\"}]"),
                found);
    }

    @Test
    void exposesNameHistory() throws Exception {
        this.key = this.key(Scope.PROFILES_READ);
        final UUID id = UUID.randomUUID();
        this.profileService.createProfile(id, name(id)).block();

        for (int i = 0; i < 2; i++) {
            final String found = this.ok(this.send("GET", "/api/profiles/" + id, null));
            assertTrue(found.contains("\"nameHistory\":[{\"name\":\"" + name(id) + "\",\"firstLogin\":\""), found);
        }
    }

    @Test
    void recordsTheLastLogin() throws Exception {
        final UUID id = UUID.randomUUID();
        this.profileService.createProfile(id, name(id)).block();
        assertNull(this.profileService.findProfileById(id).block().getLastLogin());

        final Instant before = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        this.ok(this.send("POST", "/api/profiles/" + id + "/logins", null));
        final Instant first = this.profileService.findProfileById(id).block().getLastLogin();
        assertFalse(first.isBefore(before));
        assertFalse(first.isAfter(Instant.now()));

        Thread.sleep(5);
        this.ok(this.send("POST", "/api/profiles/" + id + "/logins", null));
        assertTrue(this.profileService.findProfileById(id).block().getLastLogin().isAfter(first));
    }

    @Test
    void ignoresLastLoginSentByClients() throws Exception {
        final UUID id = UUID.randomUUID();
        this.profileService.createProfile(id, name(id)).block();
        this.ok(this.send("POST", "/api/profiles/" + id + "/logins", null));
        final Instant lastLogin = this.profileService.findProfileById(id).block().getLastLogin();

        final String json = saveJson(id, "\"" + name(id) + "\"");
        this.ok(this.send("PUT", "/api/profiles", json));
        assertEquals(lastLogin, this.profileService.findProfileById(id).block().getLastLogin());

        this.ok(this.send("PUT", "/api/profiles", json.replace("}", ",\"lastLogin\":\"2020-01-01T00:00:00Z\"}")));
        assertEquals(lastLogin, this.profileService.findProfileById(id).block().getLastLogin());
    }

    @Test
    void rejectsLoginsWithoutProfileOrWriteScope() throws Exception {
        final String path = "/api/profiles/" + UUID.randomUUID() + "/logins";
        this.fails(404, "PROFILE_NOT_FOUND", this.send("POST", path, null));
        assertEquals(403, this.send("POST", path, this.key(Scope.PROFILES_READ), null).statusCode());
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
    void updatesOnlyTheLocale() throws Exception {
        this.key = this.key(Scope.PROFILES_READ, Scope.PROFILES_WRITE);
        final UUID id = UUID.randomUUID();
        this.profileService.createProfile(id, name(id)).block();
        final Profile expected = this.profileService.findProfileById(id).block();
        expected.setCoins(42);
        this.profileService.saveProfile(expected).block();
        this.profileService.findProfileById(id).block();

        final String updated = this.ok(this.send("PUT", "/api/profiles/" + id + "/locale", "{\"locale\":\"en\"}"));
        assertTrue(updated.contains("\"locale\":\"en\""), updated);

        expected.setLocale(Locale.ENGLISH);
        assertEquals(expected, this.profileRepository.findById(id).block());
        for (int i = 0; i < 2; i++) {
            final String found = this.ok(this.send("GET", "/api/profiles/" + id, null));
            assertTrue(found.contains("\"locale\":\"en\""), found);
        }
    }

    @Test
    void rejectsInvalidLocaleUpdates() throws Exception {
        final UUID id = UUID.randomUUID();
        this.profileService.createProfile(id, name(id)).block();
        final String path = "/api/profiles/" + id + "/locale";

        for (final String body : new String[] {"{\"locale\":\"xx\"}", "{\"locale\":null}", "{}"}) {
            this.fails(400, "UNKNOWN_LANGUAGE", this.send("PUT", path, body));
        }
        assertEquals(Locale.FRENCH, this.profileRepository.findById(id).block().getLocale());

        final String body = "{\"locale\":\"en\"}";
        this.fails(404, "PROFILE_NOT_FOUND",
                this.send("PUT", "/api/profiles/" + UUID.randomUUID() + "/locale", body));
        assertEquals(403, this.send("PUT", path, this.key(Scope.PROFILES_READ), body).statusCode());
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

    private List<NameEntry> nameHistory(final UUID id) {
        return this.profileService.findProfileById(id).block().getNameHistory();
    }

    private static List<String> names(final List<NameEntry> history) {
        return history.stream().map(NameEntry::name).toList();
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
