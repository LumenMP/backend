package dev.lumenmp.backend.rank.request;

import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.UUID;

@Schema(name = "AttributionGrade", description = "Requête d'attribution d'un grade à un joueur")
public record RankGrantRequest(
        @Schema(
                description = "Identifiant unique de la source de l'attribution",
                example = "7c9e6679-7425-40de-944b-e07fc1f90ae7")
        UUID source,

        @Schema(
                description = "Identifiant unique du joueur",
                example = "daf8d074-d5a0-4b70-a3ec-7df1b18c2046",
                requiredMode = Schema.RequiredMode.REQUIRED)
        UUID owner,

        @Schema(
                description = "Identifiant du type de grade",
                example = "admin",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String rankType,

        @Schema(description = "Durée du grade au format ISO 8601, permanent si absente", example = "PT720H") @Nullable
        Duration duration) {}
