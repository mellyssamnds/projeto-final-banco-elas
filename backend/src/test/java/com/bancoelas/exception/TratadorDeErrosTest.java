package com.bancoelas.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

// Garante o contrato dos erros da API: status HTTP, mensagem e data/hora.
class TratadorDeErrosTest {

    private final TratadorDeErros tratador = new TratadorDeErros();

    @Test
    void tratarNaoEncontrado_deveRetornar404ComAMensagemDaExcecao() {
        ResponseEntity<ErroResposta> resposta = tratador.tratarNaoEncontrado(
                new NaoEncontradoException("Conta não encontrada. ID: 7"));

        assertEquals(HttpStatus.NOT_FOUND, resposta.getStatusCode());
        ErroResposta corpo = resposta.getBody();
        assertNotNull(corpo);
        assertEquals(404, corpo.status());
        assertEquals("Conta não encontrada. ID: 7", corpo.mensagem());
        assertTrue(corpo.detalhes().isEmpty());
        assertNotNull(corpo.dataHora());
    }

    @Test
    void tratarRegraNegocio_deveRetornar409ComAMensagemDaExcecao() {
        ResponseEntity<ErroResposta> resposta = tratador.tratarRegraNegocio(
                new RegraNegocioException("Saldo insuficiente."));

        assertEquals(HttpStatus.CONFLICT, resposta.getStatusCode());
        ErroResposta corpo = resposta.getBody();
        assertNotNull(corpo);
        assertEquals(409, corpo.status());
        assertEquals("Saldo insuficiente.", corpo.mensagem());
        assertTrue(corpo.detalhes().isEmpty());
        assertNotNull(corpo.dataHora());
    }

    @Test
    void tratarJsonInvalido_deveRetornar400ComMensagemPadrao() {
        HttpMessageNotReadableException excecao =
                new HttpMessageNotReadableException("JSON inválido", mock(HttpInputMessage.class));

        ResponseEntity<ErroResposta> resposta = tratador.tratarJsonInvalido(excecao);

        assertEquals(HttpStatus.BAD_REQUEST, resposta.getStatusCode());
        ErroResposta corpo = resposta.getBody();
        assertNotNull(corpo);
        assertEquals(400, corpo.status());
        assertEquals("Corpo da requisição inválido ou mal formatado.", corpo.mensagem());
        assertTrue(corpo.detalhes().isEmpty());
    }

    @Test
    void naoDeveVazarDetalhesInternosDaExcecaoDeJson() {
        HttpMessageNotReadableException excecao = new HttpMessageNotReadableException(
                "Cannot deserialize value of type com.bancoelas.model.TipoTransacao",
                mock(HttpInputMessage.class));

        ErroResposta corpo = tratador.tratarJsonInvalido(excecao).getBody();

        assertNotNull(corpo);
        assertTrue(!corpo.mensagem().contains("com.bancoelas"),
                "A mensagem ao cliente não deve expor nomes de classes internas.");
    }
}
