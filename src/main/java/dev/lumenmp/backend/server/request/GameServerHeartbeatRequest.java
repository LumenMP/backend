package dev.lumenmp.backend.server.request;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Set;
import java.util.UUID;

@Schema(name = "SignalServeur", description = "Requête d'enregistrement ou de maintien d'un serveur")
public record GameServerHeartbeatRequest(
        @Schema(
                description = "Type de serveur, de 1 à 32 caractères parmi a-z, 0-9, _ et -",
                example = "lobby",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String type,

        @Schema(description = "Adresse du serveur", example = "127.0.0.1", requiredMode = Schema.RequiredMode.REQUIRED)
        String host,

        @Schema(description = "Port du serveur", example = "25565", requiredMode = Schema.RequiredMode.REQUIRED)
        int port,

        @Schema(description = "Identifiants uniques des joueurs connectés, vide si absent")
        Set<UUID> players) {

    public GameServerHeartbeatRequest {
        players = players == null ? Set.of() : players;
    }
}
