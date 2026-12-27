package dev.lumenmp.backend.profile;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Schema(name = "Profil", description = "Représentation du profil d'un joueur")
@Document(collection = "profiles")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Profile {

    @Schema(
            description = "Identifiant unique",
            example = "daf8d074-d5a0-4b70-a3ec-7df1b18c2046",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @Id
    private UUID id;

    @Schema(description = "Nom du joueur", example = "kurai404", requiredMode = Schema.RequiredMode.REQUIRED)
    @Indexed(unique = true, collation = "{ 'locale': 'en', 'strength': 2 }")
    private String name;

    @Schema(
            description = "Identifiant Discord du joueur, absent si aucun compte n'est lié",
            example = "80351110224678912")
    @Indexed(unique = true, sparse = true)
    private String discordId;

    @Schema(description = "Nombre de tickets d'host", example = "12", requiredMode = Schema.RequiredMode.REQUIRED)
    private int hostingTickets = 0;

    @Schema(description = "Pièces", example = "500", requiredMode = Schema.RequiredMode.REQUIRED)
    private int coins = 0;

    @Schema(description = "Langue du joueur", example = "fr", requiredMode = Schema.RequiredMode.REQUIRED)
    private Locale locale = Locale.of("fr");

    @Schema(description = "Date de création du profil", requiredMode = Schema.RequiredMode.REQUIRED)
    private Instant createdAt = Instant.now();

    public Profile(final UUID id, final String name) {
        this.id = id;
        this.name = name;
    }
}
