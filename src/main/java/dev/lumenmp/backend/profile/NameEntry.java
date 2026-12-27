package dev.lumenmp.backend.profile;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "EntreePseudo", description = "Pseudo utilisé par un joueur")
public record NameEntry(
        @Schema(description = "Pseudo", example = "kurai404", requiredMode = Schema.RequiredMode.REQUIRED)
        String name,

        @Schema(description = "Date de première connexion avec ce pseudo", requiredMode = Schema.RequiredMode.REQUIRED)
        Instant firstLogin) {}
