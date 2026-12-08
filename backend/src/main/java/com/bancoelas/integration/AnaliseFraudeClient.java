package com.bancoelas.integration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Optional;

@Component
public class AnaliseFraudeClient {

    private static final Logger logger =
            LoggerFactory.getLogger(AnaliseFraudeClient.class);

    private final RestClient restClient;

    public AnaliseFraudeClient(
            @Value("${ml.api.url}") String apiUrl) {

        // Define os limites de tempo da comunicação.
        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(5));

        this.restClient = RestClient.builder()
                .baseUrl(apiUrl)
                .requestFactory(factory)
                .build();
    }

    // Envia os dados da transação ao detector de fraudes.
    public Optional<AnaliseFraudeResponse> analisarRisco(
            AnaliseFraudeRequest request) {

        try {

            AnaliseFraudeResponse response = restClient.post()
                    .uri("/predict")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(AnaliseFraudeResponse.class);

            // Impede a utilização de respostas inválidas.
            if (!respostaValida(response)) {

                logger.warn(
                        "Resposta inválida do detector de fraudes."
                );

                return Optional.empty();
            }

            return Optional.of(response);

        } catch (RestClientException e) {

            logger.warn(
                    "Falha na comunicação com o detector de fraudes: {}",
                    e.getClass().getSimpleName()
            );

            return Optional.empty();
        }
    }

    // Valida os atributos retornados pela API Python.
    private boolean respostaValida(
            AnaliseFraudeResponse response) {

        return response != null
                && response.suspeita() != null
                && response.probabilidade() != null
                && Double.isFinite(response.probabilidade())
                && response.probabilidade() >= 0.0
                && response.probabilidade() <= 1.0;
    }
}