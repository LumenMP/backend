package dev.lumenmp.backend.rank.type;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Schema(name = "TypeGrade", description = "Représentation d'un type de grade")
@Document(collection = "rank_types")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class RankType {

    @Schema(
            description = "Identifiant, de 1 à 32 caractères parmi a-z, 0-9, _ et -",
            example = "admin",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @Id
    private String id;

    @Schema(
            description = "Poids, le plus élevé détermine le grade principal",
            example = "1000",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private int weight;

    @Schema(
            description = "Donne des tickets d'host illimités",
            example = "true",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private boolean unlimitedHostingTickets;

    @Schema(description = "Grade visible", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    private boolean visible;

    @Schema(description = "Grade du staff", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    private boolean staff;
}
