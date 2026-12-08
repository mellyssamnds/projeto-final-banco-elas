package com.bancoelas.service;

import com.bancoelas.dto.ConsultaTransacaoResponse;
import com.bancoelas.dto.ConsultaTransacaoResumoResponse;
import com.bancoelas.exception.NaoEncontradoException;
import com.bancoelas.model.Conta;
import com.bancoelas.model.StatusTransacao;
import com.bancoelas.model.TipoTransacao;
import com.bancoelas.model.Transacao;
import com.bancoelas.repository.ContaRepository;
import com.bancoelas.repository.TransacaoRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConsultaTransacaoServiceTest {

    @Mock
    private TransacaoRepository transacaoRepository;

    @Mock
    private ContaRepository contaRepository;

    @InjectMocks
    private ConsultaTransacaoService service;

    private Conta contaOrigem;
    private Conta contaDestino;

    @BeforeEach
    void setUp() {
        contaOrigem = criarConta(1L);
        contaDestino = criarConta(2L);
    }

    // ---------- buscarPorId ----------

    @Test
    void buscarPorId_deveRetornarTransacaoComOrigemEDestino() {
        Transacao transacao = criarTransferencia(10L, StatusTransacao.APROVADA);
        when(transacaoRepository.findById(10L)).thenReturn(Optional.of(transacao));

        ConsultaTransacaoResponse resposta = service.buscarPorId(10L);

        assertEquals(10L, resposta.id());
        assertEquals(TipoTransacao.TRANSFERENCIA, resposta.tipo());
        assertEquals(1L, resposta.contaOrigemId());
        assertEquals(2L, resposta.contaDestinoId());
        assertEquals(StatusTransacao.APROVADA, resposta.status());
    }

    @Test
    void buscarPorId_deposito_deveTerSomenteDestino() {
        Transacao deposito = criarTransacao(11L, TipoTransacao.DEPOSITO, StatusTransacao.APROVADA);
        when(transacaoRepository.findById(11L)).thenReturn(Optional.of(deposito));

        ConsultaTransacaoResponse resposta = service.buscarPorId(11L);

        assertNull(resposta.contaOrigemId());
        assertEquals(1L, resposta.contaDestinoId());
    }

    @Test
    void buscarPorId_saque_deveTerSomenteOrigem() {
        Transacao saque = criarTransacao(12L, TipoTransacao.SAQUE, StatusTransacao.APROVADA);
        when(transacaoRepository.findById(12L)).thenReturn(Optional.of(saque));

        ConsultaTransacaoResponse resposta = service.buscarPorId(12L);

        assertEquals(1L, resposta.contaOrigemId());
        assertNull(resposta.contaDestinoId());
    }

    @Test
    void buscarPorId_inexistente_deveLancarNaoEncontrado() {
        when(transacaoRepository.findById(99L)).thenReturn(Optional.empty());

        NaoEncontradoException erro = assertThrows(NaoEncontradoException.class,
                () -> service.buscarPorId(99L));

        assertTrue(erro.getMessage().contains("99"));
    }

    // ---------- listarExtrato ----------

    @Test
    void listarExtrato_deveRetornarTransacoesNaOrdemDoRepositorio() {
        when(contaRepository.existsById(1L)).thenReturn(true);
        when(transacaoRepository.findByContaIdOrderByDataHoraDescIdDesc(1L)).thenReturn(List.of(
                criarTransferencia(20L, StatusTransacao.SUSPEITA),
                criarTransferencia(19L, StatusTransacao.APROVADA)));

        List<ConsultaTransacaoResponse> extrato = service.listarExtrato(1L);

        assertEquals(2, extrato.size());
        assertEquals(20L, extrato.get(0).id());
        assertEquals(19L, extrato.get(1).id());
    }

    @Test
    void listarExtrato_contaSemTransacoes_deveRetornarListaVazia() {
        when(contaRepository.existsById(1L)).thenReturn(true);
        when(transacaoRepository.findByContaIdOrderByDataHoraDescIdDesc(1L)).thenReturn(List.of());

        assertTrue(service.listarExtrato(1L).isEmpty());
    }

    @Test
    void listarExtrato_contaInexistente_deveLancarNaoEncontradoSemConsultarTransacoes() {
        when(contaRepository.existsById(99L)).thenReturn(false);

        assertThrows(NaoEncontradoException.class, () -> service.listarExtrato(99L));

        verifyNoInteractions(transacaoRepository);
    }

    // ---------- listarSuspeitas ----------

    @Test
    @SuppressWarnings("unchecked")
    void listarSuspeitas_deveConsultarSuspeitaEEmAnalise() {
        when(transacaoRepository.findByStatusInOrderByDataHoraDescIdDesc(any())).thenReturn(List.of(
                criarTransferencia(30L, StatusTransacao.SUSPEITA),
                criarTransferencia(29L, StatusTransacao.EM_ANALISE)));

        List<ConsultaTransacaoResponse> suspeitas = service.listarSuspeitas();

        ArgumentCaptor<Collection<StatusTransacao>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(transacaoRepository).findByStatusInOrderByDataHoraDescIdDesc(captor.capture());

        assertEquals(2, captor.getValue().size());
        assertTrue(captor.getValue().containsAll(
                List.of(StatusTransacao.SUSPEITA, StatusTransacao.EM_ANALISE)));
        assertEquals(2, suspeitas.size());
    }

    // ---------- resumir ----------

    @Test
    void resumir_deveContarCadaStatus() {
        when(contaRepository.existsById(1L)).thenReturn(true);
        when(transacaoRepository.countByContaIdAndStatus(1L, StatusTransacao.APROVADA)).thenReturn(7L);
        when(transacaoRepository.countByContaIdAndStatus(1L, StatusTransacao.EM_ANALISE)).thenReturn(2L);
        when(transacaoRepository.countByContaIdAndStatus(1L, StatusTransacao.SUSPEITA)).thenReturn(1L);

        ConsultaTransacaoResumoResponse resumo = service.resumir(1L);

        assertEquals(1L, resumo.contaId());
        assertEquals(7L, resumo.aprovadas());
        assertEquals(2L, resumo.emAnalise());
        assertEquals(1L, resumo.suspeitas());
    }

    @Test
    void resumir_contaInexistente_deveLancarNaoEncontrado() {
        when(contaRepository.existsById(99L)).thenReturn(false);

        assertThrows(NaoEncontradoException.class, () -> service.resumir(99L));

        verifyNoInteractions(transacaoRepository);
    }

    // ---------- buscarUltima ----------

    @Test
    void buscarUltima_deveRetornarATransacaoMaisRecente() {
        when(contaRepository.existsById(1L)).thenReturn(true);
        when(transacaoRepository.findFirstByContaIdOrderByDataHoraDescIdDesc(1L))
                .thenReturn(Optional.of(criarTransferencia(40L, StatusTransacao.SUSPEITA)));

        ConsultaTransacaoResponse ultima = service.buscarUltima(1L);

        assertEquals(40L, ultima.id());
        assertEquals(StatusTransacao.SUSPEITA, ultima.status());
    }

    @Test
    void buscarUltima_contaSemTransacoes_deveLancarNaoEncontrado() {
        when(contaRepository.existsById(1L)).thenReturn(true);
        when(transacaoRepository.findFirstByContaIdOrderByDataHoraDescIdDesc(1L))
                .thenReturn(Optional.empty());

        assertThrows(NaoEncontradoException.class, () -> service.buscarUltima(1L));
    }

    @Test
    void buscarUltima_contaInexistente_deveLancarNaoEncontrado() {
        when(contaRepository.existsById(99L)).thenReturn(false);

        assertThrows(NaoEncontradoException.class, () -> service.buscarUltima(99L));

        verifyNoInteractions(transacaoRepository);
    }

    // ---------- apoio ----------

    private Conta criarConta(Long id) {
        Conta conta = new Conta();
        conta.setId(id);
        return conta;
    }

    private Transacao criarTransferencia(Long id, StatusTransacao status) {
        Transacao transacao = criarTransacao(id, TipoTransacao.TRANSFERENCIA, status);
        transacao.setContaDestino(contaDestino);
        return transacao;
    }

    private Transacao criarTransacao(Long id, TipoTransacao tipo, StatusTransacao status) {
        Transacao transacao = new Transacao();
        transacao.setId(id);
        transacao.setConta(contaOrigem);
        transacao.setTipo(tipo);
        transacao.setValor(new BigDecimal("100.00"));
        transacao.setDataHora(LocalDateTime.of(2026, 12, 7, 10, 0));
        transacao.setStatus(status);
        return transacao;
    }
}
