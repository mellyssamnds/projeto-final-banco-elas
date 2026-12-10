package com.bancoelas.controller;

import com.bancoelas.dto.ContaRequest;
import com.bancoelas.dto.ContaResponse;
import com.bancoelas.exception.NaoEncontradoException;
import com.bancoelas.exception.TratadorDeErros;
import com.bancoelas.model.StatusConta;
import com.bancoelas.model.TipoConta;
import com.bancoelas.service.ContaService;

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
import java.time.LocalDate;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ContaControllerTest {

    @Mock
    private ContaService contaService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ContaController(contaService))
                .setControllerAdvice(new TratadorDeErros())
                .build();
    }

    private ContaResponse contaResposta(TipoConta tipo, BigDecimal limite) {
        return new ContaResponse(5L, 6L, "91708396", new BigDecimal("0.00"),
                tipo, limite, StatusConta.ATIVA, LocalDate.of(2026, 12, 8));
    }

    // ---------- POST /contas ----------

    @Test
    void criar_contaCorrente_deveRetornar201ComLocation() throws Exception {
        when(contaService.criar(any(ContaRequest.class)))
                .thenReturn(contaResposta(TipoConta.CORRENTE, new BigDecimal("500.00")));

        mockMvc.perform(post("/contas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\": 6, \"tipo\": \"CORRENTE\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/contas/5")))
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.clienteId").value(6))
                .andExpect(jsonPath("$.numeroConta").value("91708396"))
                .andExpect(jsonPath("$.tipo").value("CORRENTE"))
                .andExpect(jsonPath("$.limiteChequeEspecial").value(500.0))
                .andExpect(jsonPath("$.status").value("ATIVA"));
    }

    @Test
    void criar_deveRepassarClienteETipoAoService() throws Exception {
        when(contaService.criar(any(ContaRequest.class)))
                .thenReturn(contaResposta(TipoConta.POUPANCA, BigDecimal.ZERO));

        mockMvc.perform(post("/contas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\": 6, \"tipo\": \"POUPANCA\"}"))
                .andExpect(status().isCreated());

        ArgumentCaptor<ContaRequest> captor = ArgumentCaptor.forClass(ContaRequest.class);
        verify(contaService).criar(captor.capture());
        assertEquals(6L, captor.getValue().clienteId());
        assertEquals(TipoConta.POUPANCA, captor.getValue().tipo());
    }

    @Test
    void criar_semClienteId_deveRetornar400() throws Exception {
        mockMvc.perform(post("/contas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\": \"CORRENTE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes", hasItem("clienteId: ID da cliente é obrigatório.")));

        verifyNoInteractions(contaService);
    }

    @Test
    void criar_clienteIdZeroOuNegativo_deveRetornar400() throws Exception {
        mockMvc.perform(post("/contas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\": 0, \"tipo\": \"CORRENTE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes", hasItem("clienteId: ID da cliente deve ser positivo.")));

        mockMvc.perform(post("/contas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\": -3, \"tipo\": \"CORRENTE\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(contaService);
    }

    @Test
    void criar_semTipo_deveRetornar400() throws Exception {
        mockMvc.perform(post("/contas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\": 6}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes", hasItem("tipo: Tipo da conta é obrigatório.")));

        verifyNoInteractions(contaService);
    }

    @Test
    void criar_tipoInexistente_deveRetornar400() throws Exception {
        mockMvc.perform(post("/contas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\": 6, \"tipo\": \"SALARIO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Corpo da requisição inválido ou mal formatado."));

        verifyNoInteractions(contaService);
    }

    @Test
    void criar_clienteInexistente_deveRetornar404() throws Exception {
        when(contaService.criar(any(ContaRequest.class)))
                .thenThrow(new NaoEncontradoException("Cliente não encontrado. ID: 99"));

        mockMvc.perform(post("/contas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\": 99, \"tipo\": \"CORRENTE\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Cliente não encontrado. ID: 99"));
    }

    // ---------- GET /contas/{id} ----------

    @Test
    void buscarPorId_existente_deveRetornar200() throws Exception {
        when(contaService.buscarPorId(5L))
                .thenReturn(contaResposta(TipoConta.CORRENTE, new BigDecimal("500.00")));

        mockMvc.perform(get("/contas/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.saldo").value(0.0))
                .andExpect(jsonPath("$.tipo").value("CORRENTE"));
    }

    @Test
    void buscarPorId_inexistente_deveRetornar404() throws Exception {
        when(contaService.buscarPorId(99L))
                .thenThrow(new NaoEncontradoException("Conta não encontrada. ID: 99"));

        mockMvc.perform(get("/contas/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void buscarPorId_idNaoNumerico_deveRetornar400() throws Exception {
        mockMvc.perform(get("/contas/abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(contaService);
    }

    // ---------- GET /contas/numero/{numeroConta} ----------

    @Test
    void buscarPorNumeroConta_existente_deveRetornar200() throws Exception {
        when(contaService.buscarPorNumeroConta("91708396"))
                .thenReturn(contaResposta(TipoConta.CORRENTE, new BigDecimal("500.00")));

        mockMvc.perform(get("/contas/numero/91708396"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.numeroConta").value("91708396"))
                .andExpect(jsonPath("$.tipo").value("CORRENTE"));

        verify(contaService).buscarPorNumeroConta("91708396");
    }

    @Test
    void buscarPorNumeroConta_inexistente_deveRetornar404() throws Exception {
        when(contaService.buscarPorNumeroConta("00000000"))
                .thenThrow(new NaoEncontradoException("Conta não encontrada."));

        mockMvc.perform(get("/contas/numero/00000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Conta não encontrada."));
    }
}
