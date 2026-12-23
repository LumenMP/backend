package dev.lumenmp.backend.profile;

import dev.lumenmp.backend.profile.request.ProfileCreationRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RestController
@RequestMapping("/api/profiles")
@RequiredArgsConstructor
public final class ProfileController {

    private final ProfileService profileService;

    @PostMapping
    public Mono<Profile> createProfile(final @RequestBody ProfileCreationRequest request) {
        return this.profileService.createProfile(request.uniqueId(), request.name());
    }

    @PutMapping
    public Mono<Profile> saveProfile(final @RequestBody Profile profile) {
        return this.profileService.saveProfile(profile);
    }

    @GetMapping("/{id}")
    public Mono<Profile> findProfile(final @PathVariable UUID id) {
        return this.profileService.findProfileById(id);
    }

    @GetMapping("/name/{name}")
    public Mono<Profile> findProfile(final @PathVariable String name) {
        return this.profileService.findProfileByName(name);
    }
}
