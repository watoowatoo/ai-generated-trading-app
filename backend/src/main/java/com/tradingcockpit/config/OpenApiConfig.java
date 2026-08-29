package com.tradingcockpit.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI documentation, served at /swagger-ui.html. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI tradingCockpitOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Trading Cockpit API")
                        .version("0.1.0")
                        .description("""
                                Beginner focused day-trading education, monitoring and PAPER trading API.

                                Risk warning: trading involves substantial risk of loss. Nothing in this API is
                                investment advice, no strategy or signal guarantees a profit, and historical or
                                simulated results do not guarantee future results. All execution is simulated."""))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
