package dev.lumenmp.backend.rank.request;

import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.UUID;

public record RankGrantRequest(UUID source, UUID owner, String rankType, @Nullable Duration duration) {}
