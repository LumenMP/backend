package dev.lumenmp.backend.profile.request;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(name = "CreationProfil", description = "Requête de création d'un profil")
public record ProfileCreationRequest(
        @Schema(
                description = "Identifiant unique du joueur",
                example = "daf8d074-d5a0-4b70-a3ec-7df1b18c2046",
                requiredMode = Schema.RequiredMode.REQUIRED)
        UUID uniqueId,

        @Schema(
                description = "Nom du joueur, de 3 à 16 caractères parmi A-Z, a-z, 0-9 et _",
                example = "kurai404",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String name) {}
