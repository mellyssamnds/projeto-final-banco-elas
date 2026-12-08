package com.bancoelas.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Documentação da API em /swagger-ui.html (JSON em /v3/api-docs)
@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI bancoElasOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Banco Elas API")
                        .version("v1")
                        .description("API REST do Banco Elas para gestão de clientes, contas e transações financeiras, "
                                + "com análise de risco de fraude por modelo de machine learning e "
                                + "atendimento por assistente virtual, que apoia as clientes em consultas "
                                + "sem movimentar valores."));
    }
}
