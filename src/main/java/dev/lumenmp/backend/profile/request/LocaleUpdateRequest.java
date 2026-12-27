package dev.lumenmp.backend.profile.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "ChangementLangue", description = "Requête de changement de langue d'un joueur")
public record LocaleUpdateRequest(
        @Schema(
                description = "Identifiant d'une langue disponible",
                example = "fr",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String locale) {}
