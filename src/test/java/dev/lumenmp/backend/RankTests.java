package dev.lumenmp.backend;

import dev.lumenmp.backend.profile.ProfileService;
import dev.lumenmp.backend.rank.Rank;
import dev.lumenmp.backend.rank.RankRepository;
import dev.lumenmp.backend.security.Scope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RankTests extends ApiTests {

    @Autowired
    private ProfileService profileService;

    @Autowired
    private RankRepository rankRepository;

    private String type;
    private UUID owner;

    @BeforeEach
    void setUp() throws Exception {
        this.key = this.key(Scope.RANKS_READ, Scope.RANKS_WRITE, Scope.RANK_TYPES_WRITE);
        this.type = "t" + UUID.randomUUID().toString().substring(0, 8);
        this.owner = UUID.randomUUID();
        this.profileService.createProfile(this.owner, "p" + this.owner.toString().substring(0, 8)).block();
        this.ok(this.send("POST", "/api/rank-types", typeJson(this.type, 10)));
    }

    @Test
    void managesRankTypes() throws Exception {
        this.fails(409, "RANK_TYPE_ID_ALREADY_USED", this.send("POST", "/api/rank-types", typeJson(this.type, 1)));
        this.fails(400, "INVALID_RANK_TYPE_ID", this.send("POST", "/api/rank-types", typeJson("Not Valid", 1)));
        this.fails(404, "RANK_TYPE_NOT_FOUND", this.send("PUT", "/api/rank-types", typeJson("missing", 1)));

        this.ok(this.send("PUT", "/api/rank-types", typeJson(this.type, 77)));
        final String found = this.ok(this.send("GET", "/api/rank-types/" + this.type, null));
        assertTrue(found.contains("\"weight\":77") && found.contains("\"staff\":true"), found);

        final String heavier = this.type + "-top";
        this.ok(this.send("POST", "/api/rank-types", typeJson(heavier, 1000)));
        final String all = this.ok(this.send("GET", "/api/rank-types", null));
        assertTrue(all.indexOf(heavier) < all.indexOf("\"" + this.type + "\""), all);

        this.ok(this.send("DELETE", "/api/rank-types/" + heavier, null));
        assertEquals("", this.ok(this.send("GET", "/api/rank-types/" + heavier, null)));
    }

    @Test
    void createsBuiltinRankTypes() throws Exception {
        final String found = this.ok(this.send("GET", "/api/rank-types/default", null));
        assertTrue(found.contains("\"id\":\"default\""), found);
    }

    @Test
    void grantsAndRevokesRanks() throws Exception {
        final String granted = this.ok(this.send("POST", "/api/ranks", this.grantJson(this.owner, this.type, "\"P30D\"")));
        assertTrue(granted.contains("PT720H"), granted);

        final Rank rank = this.rankRepository.findByOwnerOrderByGrantedAtDesc(this.owner).blockFirst();
        assertEquals(Duration.ofDays(30), rank.getDuration());
        assertTrue(this.ok(this.send("GET", "/api/ranks/" + rank.getId(), null)).contains(this.type));

        this.ok(this.send("DELETE", "/api/ranks/" + rank.getId(), null));
        this.fails(404, "RANK_NOT_FOUND", this.send("DELETE", "/api/ranks/" + rank.getId(), null));
        this.ok(this.send("DELETE", "/api/rank-types/" + this.type, null));
    }

    @Test
    void deletingATypeDeletesOnlyItsRanks() throws Exception {
        final String other = this.type + "-other";
        this.ok(this.send("POST", "/api/rank-types", typeJson(other, 1)));
        this.ok(this.send("POST", "/api/ranks", this.grantJson(this.owner, this.type, "null")));
        this.ok(this.send("POST", "/api/ranks", this.grantJson(this.owner, this.type, "\"P1D\"")));
        this.ok(this.send("POST", "/api/ranks", this.grantJson(this.owner, other, "null")));

        this.ok(this.send("DELETE", "/api/rank-types/" + this.type, null));

        assertEquals("", this.ok(this.send("GET", "/api/rank-types/" + this.type, null)));
        final var remaining = this.rankRepository.findByOwnerOrderByGrantedAtDesc(this.owner).collectList().block();
        assertEquals(1, remaining.size());
        assertEquals(other, remaining.getFirst().getRankType());
        this.fails(404, "RANK_TYPE_NOT_FOUND", this.send("DELETE", "/api/rank-types/" + this.type, null));
    }

    @Test
    void rejectsInvalidGrants() throws Exception {
        this.fails(404, "PROFILE_NOT_FOUND",
                this.send("POST", "/api/ranks", this.grantJson(UUID.randomUUID(), this.type, "null")));
        this.fails(404, "RANK_TYPE_NOT_FOUND",
                this.send("POST", "/api/ranks", this.grantJson(this.owner, "missing", "null")));
        for (final String duration : new String[] {"\"PT0S\"", "\"PT-1H\"", "\"P40000D\""}) {
            this.fails(400, "INVALID_RANK_DURATION",
                    this.send("POST", "/api/ranks", this.grantJson(this.owner, this.type, duration)));
        }
    }

    @Test
    void activeRanksExcludeExpiredOnes() throws Exception {
        final Rank expired = new Rank(UUID.randomUUID(), null, this.owner, this.type,
                Duration.ofDays(1), Instant.now().minus(Duration.ofDays(2)));
        this.rankRepository.insert(expired).block();
        this.ok(this.send("POST", "/api/ranks", this.grantJson(this.owner, this.type, "null")));

        final String all = this.ok(this.send("GET", "/api/ranks/owner/" + this.owner, null));
        final String active = this.ok(this.send("GET", "/api/ranks/owner/" + this.owner + "/active", null));
        assertTrue(all.contains(expired.getId().toString()), all);
        assertFalse(active.contains(expired.getId().toString()), active);
        assertTrue(active.contains(this.type), active);
    }

    @Test
    void primaryRankTypeIsTheHeaviestActiveOne() throws Exception {
        final String path = "/api/ranks/owner/" + this.owner + "/primary";
        final Rank expired = new Rank(UUID.randomUUID(), null, this.owner, "admin",
                Duration.ofDays(1), Instant.now().minus(Duration.ofDays(2)));
        this.rankRepository.insert(expired).block();
        assertTrue(this.ok(this.send("GET", path, null)).contains("\"id\":\"default\""));

        final String heavier = this.type + "-top";
        this.ok(this.send("POST", "/api/rank-types", typeJson(heavier, 20)));
        this.ok(this.send("POST", "/api/ranks", this.grantJson(this.owner, heavier, "null")));
        this.ok(this.send("POST", "/api/ranks", this.grantJson(this.owner, this.type, "null")));
        assertTrue(this.ok(this.send("GET", path, null)).contains("\"id\":\"" + heavier + "\""));

        this.ok(this.send("DELETE", "/api/rank-types/" + heavier, null));
        assertTrue(this.ok(this.send("GET", path, null)).contains("\"id\":\"" + this.type + "\""));
    }

    @Test
    void refusesToDeleteTheDefaultRankType() throws Exception {
        this.fails(409, "RANK_TYPE_NOT_DELETABLE", this.send("DELETE", "/api/rank-types/default", null));
        this.ok(this.send("GET", "/api/rank-types/default", null));
    }

    @Test
    void enforcesScopes() throws Exception {
        this.key = this.key(Scope.RANKS_WRITE);
        assertEquals(403, this.send("POST", "/api/rank-types", typeJson("nope", 1)).statusCode());
        assertEquals(403, this.send("GET", "/api/rank-types", null).statusCode());
        this.key = this.key(Scope.RANKS_READ, Scope.RANK_TYPES_WRITE);
        assertEquals(403, this.send("POST", "/api/ranks", "{}").statusCode());
        assertEquals(403, this.send("DELETE", "/api/ranks/" + UUID.randomUUID(), null).statusCode());
    }

    private static String typeJson(final String id, final int weight) {
        return "{\"id\":\"%s\",\"weight\":%d,\"unlimitedHostingTickets\":false,\"visible\":true,\"staff\":true}"
                .formatted(id, weight);
    }

    private String grantJson(final UUID owner, final String type, final String duration) {
        return "{\"owner\":\"%s\",\"rankType\":\"%s\",\"duration\":%s}".formatted(owner, type, duration);
    }
}
