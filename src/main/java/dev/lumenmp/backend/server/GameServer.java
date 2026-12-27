package dev.lumenmp.backend.server;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "Serveur", description = "Représentation d'un serveur de jeu")
public record GameServer(
        @Schema(description = "Nom du serveur", example = "lobby-1", requiredMode = Schema.RequiredMode.REQUIRED)
        String name,

        @Schema(
                description = "Type de serveur, de 1 à 32 caractères parmi a-z, 0-9, _ et -",
                example = "lobby",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String type,

        @Schema(description = "Adresse du serveur", example = "127.0.0.1", requiredMode = Schema.RequiredMode.REQUIRED)
        String host,

        @Schema(description = "Port du serveur", example = "25565", requiredMode = Schema.RequiredMode.REQUIRED)
        int port) {}
