package com.skillswap.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Configures OpenAPI 3 metadata and the Bearer JWT scheme used in Swagger UI.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "SkillSwap REST API",
                version = "0.1.0",
                description = "Cashless peer-to-peer skill exchange platform API.",
                contact = @Contact(name = "SkillSwap Engineering")
        )
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT"
)
public class OpenApiConfig {
}
