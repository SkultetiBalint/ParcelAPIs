package org.example.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("ParcelAPI — Csomagautomata kezelő API")
                        .version("1.0.0")
                        .description("""
                                Csomagautomaták (APM — Automated Parcel Machine) és csomagok életciklusát
                                kezelő REST API. JWT alapú hitelesítéssel, három szerepkörrel
                                (ADMIN / OPERATOR / CLIENT). Minden hibaválasz egységes
                                ErrorResponseDTO formátumban érkezik mezőszintű validációs hibákkal.
                                """)
                        .contact(new Contact().name("ParcelAPI csapat"))
                        .license(new License().name("Szakdolgozat — oktatási célú"))
                )
                .servers(List.of(
                        new Server().url("http://localhost:8081").description("Lokális ParcelAPI"),
                        new Server().url("http://localhost:8082").description("Gateway")
                ))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth",
                                new SecurityScheme()
                                        .name("bearerAuth")
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("JWT token: a /auth/login végponttól kapott token-t kell beadni.")
                        )
                );
    }
}
