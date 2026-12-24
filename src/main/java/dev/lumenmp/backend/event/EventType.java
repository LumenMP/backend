package dev.lumenmp.backend.event;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum EventType {
    PROFILE_CHANGED("profile.changed"),
    RANKS_CHANGED("ranks.changed"),
    RANK_TYPE_CHANGED("rank-type.changed"),
    RANK_TYPE_DELETED("rank-type.deleted"),
    SERVERS_CHANGED("servers.changed"),
    SERVER_PLAYERS_CHANGED("server-players.changed"),
    ;

    private final String value;
}
