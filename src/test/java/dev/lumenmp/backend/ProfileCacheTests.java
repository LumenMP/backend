package dev.lumenmp.backend;

import dev.lumenmp.backend.profile.Profile;
import dev.lumenmp.backend.profile.ProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ProfileCacheTests {

    @Autowired
    private ProfileService profileService;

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

    private static String name(final UUID id) {
        return "c" + id.toString().substring(0, 8);
    }
}
