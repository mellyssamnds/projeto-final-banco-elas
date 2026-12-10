package com.bancoelas.controller;

import com.bancoelas.dto.ConsultaTransacaoResponse;
import com.bancoelas.dto.ConsultaTransacaoResumoResponse;
import com.bancoelas.exception.NaoEncontradoException;
import com.bancoelas.exception.TratadorDeErros;
import com.bancoelas.model.CategoriaTransacao;
import com.bancoelas.model.Modalidade;
import com.bancoelas.model.RiscoFraude;
import com.bancoelas.model.StatusTransacao;
import com.bancoelas.model.TipoTransacao;
import com.bancoelas.service.ConsultaTransacaoService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ConsultaTransacaoControllerTest {

    @Mock
    private ConsultaTransacaoService consultaService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ConsultaTransacaoController(consultaService))
                .setControllerAdvice(new TratadorDeErros())
                .build();
    }

    private ConsultaTransacaoResponse transacao(Long id, StatusTransacao status, RiscoFraude risco, Double prob) {
        return new ConsultaTransacaoResponse(id, TipoTransacao.TRANSFERENCIA, 5L, 6L,"99000005", "99000006",
                new BigDecimal("50.25"), Modalidade.PIX, CategoriaTransacao.MERCADO,
                LocalDateTime.of(2026, 12, 8, 18, 24), status, risco, prob);
    }

    // ---------- GET /transacoes/{id} ----------

    @Test
    void buscarPorId_existente_deveRetornar200() throws Exception {
        when(consultaService.buscarPorId(13L))
                .thenReturn(transacao(13L, StatusTransacao.SUSPEITA, RiscoFraude.ALTO, 1.0));

        mockMvc.perform(get("/transacoes/13"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(13))
                .andExpect(jsonPath("$.status").value("SUSPEITA"))
                .andExpect(jsonPath("$.riscoFraude").value("ALTO"))
                .andExpect(jsonPath("$.probabilidadeFraude").value(1.0));
    }

    @Test
    void buscarPorId_inexistente_deveRetornar404() throws Exception {
        when(consultaService.buscarPorId(99L))
                .thenThrow(new NaoEncontradoException("Transação não encontrada. ID: 99"));

        mockMvc.perform(get("/transacoes/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Transação não encontrada. ID: 99"));
    }

    @Test
    void buscarPorId_idNaoNumerico_deveRetornar400() throws Exception {
        mockMvc.perform(get("/transacoes/abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(consultaService);
    }

    // ---------- GET /transacoes/suspeitas ----------

    @Test
    void listarSuspeitas_deveRetornar200ComAsTransacoesMonitoradas() throws Exception {
        when(consultaService.listarSuspeitas()).thenReturn(List.of(
                transacao(13L, StatusTransacao.SUSPEITA, RiscoFraude.ALTO, 1.0),
                transacao(8L, StatusTransacao.EM_ANALISE, RiscoFraude.MEDIO, 0.62)));

        mockMvc.perform(get("/transacoes/suspeitas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].status").value("SUSPEITA"))
                .andExpect(jsonPath("$[1].status").value("EM_ANALISE"));
    }

    @Test
    void listarSuspeitas_naoDeveSerConfundidaComBuscaPorId() throws Exception {
        // "suspeitas" é um caminho fixo e tem prioridade sobre "/transacoes/{id}".
        when(consultaService.listarSuspeitas()).thenReturn(List.of());

        mockMvc.perform(get("/transacoes/suspeitas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(consultaService).listarSuspeitas();
        verify(consultaService, never()).buscarPorId(org.mockito.ArgumentMatchers.anyLong());
    }

    // ---------- GET /contas/{id}/transacoes ----------

    @Test
    void listarExtrato_deveRetornar200NaOrdemDoService() throws Exception {
        when(consultaService.listarExtrato(5L)).thenReturn(List.of(
                transacao(13L, StatusTransacao.SUSPEITA, RiscoFraude.ALTO, 1.0),
                transacao(12L, StatusTransacao.APROVADA, null, null)));

        mockMvc.perform(get("/contas/5/transacoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(13))
                .andExpect(jsonPath("$[1].id").value(12));
    }

    @Test
    void listarExtrato_contaSemTransacoes_deveRetornar200ComListaVazia() throws Exception {
        when(consultaService.listarExtrato(5L)).thenReturn(List.of());

        mockMvc.perform(get("/contas/5/transacoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listarExtrato_contaInexistente_deveRetornar404() throws Exception {
        when(consultaService.listarExtrato(99L))
                .thenThrow(new NaoEncontradoException("Conta não encontrada. ID: 99"));

        mockMvc.perform(get("/contas/99/transacoes"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Conta não encontrada. ID: 99"));
    }

    // ---------- GET /contas/{id}/resumo ----------

    @Test
    void resumir_deveRetornar200ComOsTotaisPorStatus() throws Exception {
        when(consultaService.resumir(5L)).thenReturn(new ConsultaTransacaoResumoResponse(5L, 1, 0, 1));

        mockMvc.perform(get("/contas/5/resumo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contaId").value(5))
                .andExpect(jsonPath("$.aprovadas").value(1))
                .andExpect(jsonPath("$.emAnalise").value(0))
                .andExpect(jsonPath("$.suspeitas").value(1));
    }

    @Test
    void resumir_contaInexistente_deveRetornar404() throws Exception {
        when(consultaService.resumir(99L))
                .thenThrow(new NaoEncontradoException("Conta não encontrada. ID: 99"));

        mockMvc.perform(get("/contas/99/resumo"))
                .andExpect(status().isNotFound());
    }

    @Test
    void resumir_idNaoNumerico_deveRetornar400() throws Exception {
        mockMvc.perform(get("/contas/abc/resumo"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(consultaService);
    }
}
