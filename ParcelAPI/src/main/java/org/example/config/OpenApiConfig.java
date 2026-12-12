package org.example.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI leírás. A Swagger UI a /swagger-ui.html címen érhető el (csak a
 * belső hálózaton / fejlesztéskor; élesben a backend portja nincs kitéve).
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI(@Value("${info.app.version:dev}") String version) {
        return new OpenAPI()
                .info(new Info()
                        .title("ParcelAPI - csomagautomata-kezelő API")
                        .version(version)
                        .description("""
                                Csomagautomaták (APM) és csomagok életciklusát kezelő REST API.
                                Hitelesítés: JWT (POST /api/v1/auth/login). Szerepkörök: ADMIN, OPERATOR, CLIENT.
                                Minden hiba egységes ErrorResponseDTO formátumú (httpStatusCode, ownStatusCode,
                                message, path, requestId, fieldErrors).
                                """)
                        .license(new License().name("MIT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .name("bearerAuth")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("A POST /api/v1/auth/login válaszában kapott token")));
    }
}
