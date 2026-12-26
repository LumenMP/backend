package dev.lumenmp.backend.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(title = "LumenMP", version = "0.0.1"),
        security = @SecurityRequirement(name = OpenApiConfig.API_KEY_SCHEME))
@SecurityScheme(
        name = OpenApiConfig.API_KEY_SCHEME,
        description = "Clé API disposant des permissions requises par l'endpoint",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer")
public class OpenApiConfig {

    static final String API_KEY_SCHEME = "CleAPI";
}
