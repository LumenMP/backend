package dev.lumenmp.backend.link.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "LiaisonDiscord", description = "Requête de liaison d'un compte Discord à un profil")
public record DiscordLinkRequest(
        @Schema(
                description = "Code de liaison, insensible à la casse",
                example = "K7PX2MQA",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String code,

        @Schema(
                description = "Identifiant Discord du joueur",
                example = "80351110224678912",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String discordId) {}
