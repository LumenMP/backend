package dev.lumenmp.backend.rank;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Schema(name = "Grade", description = "Représentation d'un grade attribué à un joueur")
@Document(collection = "ranks")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Rank {

    @Schema(
            description = "Identifiant unique",
            example = "3f2b8c1e-6a4d-4e7b-9c55-1d0e8f7a2b34",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @Id
    private UUID id;

    @Schema(
            description = "Identifiant unique de la source de l'attribution",
            example = "7c9e6679-7425-40de-944b-e07fc1f90ae7")
    private UUID source;

    @Schema(
            description = "Identifiant unique du joueur",
            example = "daf8d074-d5a0-4b70-a3ec-7df1b18c2046",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @Indexed
    private UUID owner;

    @Schema(
            description = "Identifiant du type de grade",
            example = "admin",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String rankType;

    @Schema(description = "Durée du grade au format ISO 8601, permanent si absente", example = "PT720H")
    private Duration duration;

    @Schema(description = "Date d'attribution du grade", requiredMode = Schema.RequiredMode.REQUIRED)
    private Instant grantedAt;

    public boolean expired(final Instant now) {
        return this.duration != null && !now.isBefore(this.grantedAt.plus(this.duration));
    }
}
