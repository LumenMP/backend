package dev.lumenmp.backend.profile;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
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

    @Schema(
            description = "Date de dernière connexion, absente si le joueur ne s'est jamais connecté. "
                    + "Géré par le serveur, ignoré lors d'une sauvegarde",
            accessMode = Schema.AccessMode.READ_ONLY)
    private Instant lastLogin;

    @Schema(
            description =
                    "Pseudos utilisés par le joueur, du plus ancien au plus récent selon leur première connexion. "
                            + "Géré par le serveur, ignoré lors d'une sauvegarde",
            accessMode = Schema.AccessMode.READ_ONLY)
    private List<NameEntry> nameHistory = List.of();

    public Profile(final UUID id, final String name) {
        this.id = id;
        this.name = name;
        this.nameHistory = List.of(new NameEntry(name, this.createdAt));
    }

    public List<NameEntry> getNameHistory() {
        return this.nameHistory == null || this.nameHistory.isEmpty()
                ? List.of(new NameEntry(this.name, this.createdAt))
                : this.nameHistory;
    }

    public List<NameEntry> nameHistoryIncluding(final String newName) {
        final List<NameEntry> history = new ArrayList<>(this.getNameHistory());
        if (history.stream().noneMatch(entry -> entry.name().equals(newName))) {
            history.add(new NameEntry(newName, Instant.now()));
        }
        return history;
    }
}
