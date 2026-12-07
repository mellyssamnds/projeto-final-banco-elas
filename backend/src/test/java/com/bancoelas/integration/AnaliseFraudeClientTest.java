package com.bancoelas.integration;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AnaliseFraudeClientTest {

    private HttpServer servidor;
    private AnaliseFraudeClient client;
    private AnaliseFraudeRequest request;

    @BeforeEach
    void configurar() throws IOException {

        // Cria um servidor HTTP local em uma porta livre.
        servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0
        );

        servidor.start();

        String url = "http://127.0.0.1:"
                + servidor.getAddress().getPort();

        client = new AnaliseFraudeClient(url);

        // Dados fictícios utilizados exclusivamente nos testes.
        request = new AnaliseFraudeRequest(
                "2026-12-07T13:00:00",
                39,
                "corrente",
                "transferencia",
                "pix",
                "familia",
                new BigDecimal("150.00"),
                new BigDecimal("1000.00"),
                "nao",
                100L,
                2L
        );
    }

    @AfterEach
    void encerrar() {

        if (servidor != null) {
            servidor.stop(0);
        }
    }

    // Configura a resposta simulada da API Python.
    private void simularResposta(
            int statusHttp, String json) {

        servidor.createContext("/predict", exchange -> {

            try {

                exchange.getRequestBody().readAllBytes();

                byte[] resposta =
                        json.getBytes(StandardCharsets.UTF_8);

                exchange.getResponseHeaders().set(
                        "Content-Type", "application/json"
                );

                exchange.sendResponseHeaders(
                        statusHttp, resposta.length
                );

                exchange.getResponseBody().write(resposta);

            } finally {

                exchange.close();
            }
        });
    }

    @Test
    void deveReceberRespostaValidaDoDetector() {

        // Arrange
        simularResposta(200, """
                {
                    "suspeita": false,
                    "probabilidade": 0.10
                }
                """);

        // Act
        Optional<AnaliseFraudeResponse> resultado =
                client.analisarRisco(request);

        // Assert
        assertTrue(resultado.isPresent());
        assertFalse(resultado.get().suspeita());
        assertEquals(
                0.10,
                resultado.get().probabilidade(),
                0.0001
        );
    }

    @Test
    void deveReceberRespostaComSuspeitaDeFraude() {

        // Arrange
        simularResposta(200, """
                {
                    "suspeita": true,
                    "probabilidade": 0.947
                }
                """);

        // Act
        Optional<AnaliseFraudeResponse> resultado =
                client.analisarRisco(request);

        // Assert
        assertTrue(resultado.isPresent());
        assertTrue(resultado.get().suspeita());
        assertEquals(
                0.947,
                resultado.get().probabilidade(),
                0.0001
        );
    }

    @Test
    void deveRejeitarRespostaSemProbabilidade() {

        // Arrange
        simularResposta(200, """
                {
                    "suspeita": false
                }
                """);

        // Act
        Optional<AnaliseFraudeResponse> resultado =
                client.analisarRisco(request);

        // Assert
        assertTrue(resultado.isEmpty());
    }

    @Test
    void deveRejeitarProbabilidadeInvalida() {

        // Arrange
        simularResposta(200, """
                {
                    "suspeita": true,
                    "probabilidade": 1.50
                }
                """);

        // Act
        Optional<AnaliseFraudeResponse> resultado =
                client.analisarRisco(request);

        // Assert
        assertTrue(resultado.isEmpty());
    }

    @Test
    void deveTratarErroHttpDoDetector() {

        // Arrange
        simularResposta(500, """
                {
                    "detail": "Erro interno."
                }
                """);

        // Act
        Optional<AnaliseFraudeResponse> resultado =
                client.analisarRisco(request);

        // Assert
        assertTrue(resultado.isEmpty());
    }

    @Test
    void deveTratarDetectorIndisponivel() {

        // Arrange
        servidor.stop(0);
        servidor = null;

        // Act
        Optional<AnaliseFraudeResponse> resultado =
                client.analisarRisco(request);

        // Assert
        assertTrue(resultado.isEmpty());
    }
}