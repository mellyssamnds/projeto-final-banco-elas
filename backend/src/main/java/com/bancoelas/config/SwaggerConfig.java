package com.bancoelas.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Documentação da API em /swagger-ui.html (JSON em /v3/api-docs)
@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI bancoElasOpenAPI() {
        return new OpenAPI()
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .info(new Info()
                        .title("Banco Elas API")
                        .version("v1")
                        .description("API REST do Banco Elas para gestão de clientes, contas e transações financeiras, "
                                + "com análise de risco de fraude por modelo de machine learning e "
                                + "atendimento por assistente virtual, que apoia as clientes em consultas "
                                + "sem movimentar valores."));
    }
}
