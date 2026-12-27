package dev.lumenmp.backend.language;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Schema(name = "Langue", description = "Représentation d'une langue disponible")
@Document(collection = "languages")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Language {

    @Schema(
            description = "Identifiant, sous forme de tag BCP 47",
            example = "fr",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @Id
    private String id;

    @Schema(
            description = "Identifiant de la texture de tête sur textures.minecraft.net",
            example = "51269a067ee37e63635ca1e723b676f139dc2dbddff96bbfef99d8b35c996bc",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String headTexture;
}
