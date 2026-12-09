package com.bancoelas.controller;

import com.bancoelas.dto.TransacaoRequestDTO;
import com.bancoelas.dto.TransacaoResponseDTO;
import com.bancoelas.exception.NaoEncontradoException;
import com.bancoelas.exception.RegraNegocioException;
import com.bancoelas.exception.TratadorDeErros;
import com.bancoelas.model.CategoriaTransacao;
import com.bancoelas.model.Modalidade;
import com.bancoelas.model.RiscoFraude;
import com.bancoelas.model.StatusTransacao;
import com.bancoelas.model.TipoTransacao;
import com.bancoelas.service.TransacaoService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TransacaoControllerTest {

    private static final String TRANSFERENCIA = """
            {
              "tipo": "TRANSFERENCIA",
              "valor": 50.25,
              "contaOrigemId": 5,
              "contaDestinoId": 6,
              "modalidade": "PIX",
              "categoria": "MERCADO"
            }
            """;

    @Mock
    private TransacaoService transacaoService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TransacaoController(transacaoService))
                .setControllerAdvice(new TratadorDeErros())
                .build();
    }

    private TransacaoResponseDTO respostaTransferencia(StatusTransacao status, RiscoFraude risco, Double prob) {
        return new TransacaoResponseDTO(13L, TipoTransacao.TRANSFERENCIA, 5L, 6L,
                new BigDecimal("50.25"), Modalidade.PIX, CategoriaTransacao.MERCADO,
                LocalDateTime.of(2026, 12, 8, 18, 24), status, risco, prob);
    }

    // ---------- sucesso ----------

    @Test
    void realizar_transferenciaAprovada_deveRetornar201() throws Exception {
        when(transacaoService.realizar(any(TransacaoRequestDTO.class)))
                .thenReturn(respostaTransferencia(StatusTransacao.APROVADA, RiscoFraude.BAIXO, 0.12));

        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TRANSFERENCIA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(13))
                .andExpect(jsonPath("$.status").value("APROVADA"))
                .andExpect(jsonPath("$.riscoFraude").value("BAIXO"))
                .andExpect(jsonPath("$.contaOrigemId").value(5))
                .andExpect(jsonPath("$.contaDestinoId").value(6));
    }

    @Test
    void realizar_transferenciaSuspeita_deveRetornar201ComStatusSuspeita() throws Exception {
        // A transação suspeita é registrada, então a resposta é 201 (e não um erro).
        when(transacaoService.realizar(any(TransacaoRequestDTO.class)))
                .thenReturn(respostaTransferencia(StatusTransacao.SUSPEITA, RiscoFraude.ALTO, 1.0));

        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TRANSFERENCIA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUSPEITA"))
                .andExpect(jsonPath("$.riscoFraude").value("ALTO"))
                .andExpect(jsonPath("$.probabilidadeFraude").value(1.0));
    }

    @Test
    void realizar_detectorIndisponivel_deveRetornar201ComStatusPendente() throws Exception {
        when(transacaoService.realizar(any(TransacaoRequestDTO.class)))
                .thenReturn(respostaTransferencia(StatusTransacao.PENDENTE, null, null));

        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TRANSFERENCIA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"));
    }

    @Test
    void realizar_deveRepassarTodosOsCamposAoService() throws Exception {
        when(transacaoService.realizar(any(TransacaoRequestDTO.class)))
                .thenReturn(respostaTransferencia(StatusTransacao.APROVADA, RiscoFraude.BAIXO, 0.1));

        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TRANSFERENCIA))
                .andExpect(status().isCreated());

        ArgumentCaptor<TransacaoRequestDTO> captor = ArgumentCaptor.forClass(TransacaoRequestDTO.class);
        verify(transacaoService).realizar(captor.capture());
        TransacaoRequestDTO enviado = captor.getValue();
        assertEquals(TipoTransacao.TRANSFERENCIA, enviado.tipo());
        assertEquals(0, new BigDecimal("50.25").compareTo(enviado.valor()));
        assertEquals(5L, enviado.contaOrigemId());
        assertEquals(6L, enviado.contaDestinoId());
        assertEquals(Modalidade.PIX, enviado.modalidade());
        assertEquals(CategoriaTransacao.MERCADO, enviado.categoria());
    }

    @Test
    void realizar_depositoSemOrigemEModalidade_deveSerAceitoNaValidacao() throws Exception {
        TransacaoResponseDTO deposito = new TransacaoResponseDTO(12L, TipoTransacao.DEPOSITO, null, 5L,
                new BigDecimal("1000.00"), Modalidade.NAO_SE_APLICA, CategoriaTransacao.DEPOSITO,
                LocalDateTime.of(2026, 12, 8, 18, 23), StatusTransacao.APROVADA, null, null);
        when(transacaoService.realizar(any(TransacaoRequestDTO.class))).thenReturn(deposito);

        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\": \"DEPOSITO\", \"valor\": 1000.00, \"contaDestinoId\": 5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("APROVADA"));

        ArgumentCaptor<TransacaoRequestDTO> captor = ArgumentCaptor.forClass(TransacaoRequestDTO.class);
        verify(transacaoService).realizar(captor.capture());
        assertNull(captor.getValue().contaOrigemId());
    }

    // ---------- validação (400) ----------

    @Test
    void realizar_semTipoEValor_deveRetornar400() throws Exception {
        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes", hasItem("tipo: Tipo de transação é obrigatório.")))
                .andExpect(jsonPath("$.detalhes", hasItem("valor: Valor é obrigatório.")));

        verifyNoInteractions(transacaoService);
    }

    @Test
    void realizar_valorZero_deveRetornar400() throws Exception {
        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TRANSFERENCIA.replace("50.25", "0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes", hasItem("valor: Valor deve ser maior que zero.")));

        verifyNoInteractions(transacaoService);
    }

    @Test
    void realizar_valorNegativo_deveRetornar400() throws Exception {
        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TRANSFERENCIA.replace("50.25", "-10")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(transacaoService);
    }

    @Test
    void realizar_valorComTresCasasDecimais_deveRetornar400() throws Exception {
        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TRANSFERENCIA.replace("50.25", "10.123")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes",
                        hasItem("valor: Valor deve possuir até 13 dígitos inteiros e 2 casas decimais.")));

        verifyNoInteractions(transacaoService);
    }

    @Test
    void realizar_idDeContaZeroOuNegativo_deveRetornar400() throws Exception {
        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TRANSFERENCIA.replace("\"contaOrigemId\": 5", "\"contaOrigemId\": 0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes", hasItem("contaOrigemId: ID da conta de origem deve ser positivo.")));

        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TRANSFERENCIA.replace("\"contaDestinoId\": 6", "\"contaDestinoId\": -1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes", hasItem("contaDestinoId: ID da conta de destino deve ser positivo.")));

        verifyNoInteractions(transacaoService);
    }

    @Test
    void realizar_tipoModalidadeOuCategoriaInexistente_deveRetornar400() throws Exception {
        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TRANSFERENCIA.replace("TRANSFERENCIA", "EMPRESTIMO")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TRANSFERENCIA.replace("PIX", "DOC")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TRANSFERENCIA.replace("MERCADO", "VIAGEM")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(transacaoService);
    }

    @Test
    void realizar_jsonMalFormatado_deveRetornar400() throws Exception {
        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("isto não é json"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(transacaoService);
    }

    // ---------- regras de negócio (409) e inexistentes (404) ----------

    @Test
    void realizar_saldoInsuficiente_deveRetornar409() throws Exception {
        when(transacaoService.realizar(any(TransacaoRequestDTO.class)))
                .thenThrow(new RegraNegocioException("Saldo insuficiente."));

        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TRANSFERENCIA))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.mensagem").value("Saldo insuficiente."));
    }

    @Test
    void realizar_contasIguais_deveRetornar409() throws Exception {
        when(transacaoService.realizar(any(TransacaoRequestDTO.class)))
                .thenThrow(new RegraNegocioException("As contas de origem e destino devem ser diferentes."));

        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TRANSFERENCIA))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value("As contas de origem e destino devem ser diferentes."));
    }

    @Test
    void realizar_contaInexistente_deveRetornar404() throws Exception {
        when(transacaoService.realizar(any(TransacaoRequestDTO.class)))
                .thenThrow(new NaoEncontradoException("Conta não encontrada. ID: 6"));

        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TRANSFERENCIA))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
