package dev.lumenmp.backend.profile.request;

import java.util.UUID;

public record ProfileCreationRequest(UUID uniqueId, String name) {}
