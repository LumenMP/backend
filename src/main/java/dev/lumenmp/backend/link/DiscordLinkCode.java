package dev.lumenmp.backend.link;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "CodeLiaisonDiscord", description = "Code temporaire à usage unique liant un profil à un compte Discord")
public record DiscordLinkCode(
        @Schema(
                description = "Code à transmettre au bot Discord",
                example = "K7PX2MQA",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String code,

        @Schema(description = "Date d'expiration du code", requiredMode = Schema.RequiredMode.REQUIRED)
        Instant expiresAt) {}
