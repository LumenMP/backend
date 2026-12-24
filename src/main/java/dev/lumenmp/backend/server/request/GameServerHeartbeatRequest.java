package dev.lumenmp.backend.server.request;

import java.util.Set;
import java.util.UUID;

public record GameServerHeartbeatRequest(String type, String host, int port, Set<UUID> players) {

    public GameServerHeartbeatRequest {
        players = players == null ? Set.of() : players;
    }
}
