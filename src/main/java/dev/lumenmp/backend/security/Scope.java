package dev.lumenmp.backend.security;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

@Getter
@RequiredArgsConstructor
public enum Scope {
    PROFILES_READ("profiles:read"),
    PROFILES_WRITE("profiles:write"),
    DISCORD_LINKS_WRITE("discord-links:write"),
    LANGUAGES_WRITE("languages:write"),
    RANKS_READ("ranks:read"),
    RANKS_WRITE("ranks:write"),
    RANK_TYPES_WRITE("rank-types:write"),
    SERVERS_READ("servers:read"),
    SERVERS_WRITE("servers:write"),
    METRICS_READ("metrics:read"),
    ;

    private final String value;

    public static Scope fromValue(final String value) {
        return Arrays.stream(values())
                .filter(scope -> scope.value.equals(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown scope: " + value));
    }
}
