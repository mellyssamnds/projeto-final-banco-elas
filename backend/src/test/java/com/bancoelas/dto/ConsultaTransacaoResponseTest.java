package com.bancoelas.dto;

import com.bancoelas.model.CategoriaTransacao;
import com.bancoelas.model.Conta;
import com.bancoelas.model.Modalidade;
import com.bancoelas.model.RiscoFraude;
import com.bancoelas.model.StatusTransacao;
import com.bancoelas.model.TipoTransacao;
import com.bancoelas.model.Transacao;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

// Conversão entidade -> DTO usada pelas consultas (extrato, detalhe e monitoramento).
class ConsultaTransacaoResponseTest {

    private static final LocalDateTime DATA = LocalDateTime.of(2026, 12, 8, 18, 24);

    private Conta conta(Long id) {
        Conta conta = new Conta();
        conta.setId(id);
        return conta;
    }

    private Transacao transacao(TipoTransacao tipo) {
        Transacao transacao = new Transacao();
        transacao.setId(13L);
        transacao.setConta(conta(5L));
        transacao.setTipo(tipo);
        transacao.setValor(new BigDecimal("50.25"));
        transacao.setDataHora(DATA);
        transacao.setStatus(StatusTransacao.SUSPEITA);
        return transacao;
    }

    @Test
    void de_transferencia_devePreencherOrigemEDestino() {
        Transacao transacao = transacao(TipoTransacao.TRANSFERENCIA);
        transacao.setContaDestino(conta(6L));

        ConsultaTransacaoResponse dto = ConsultaTransacaoResponse.de(transacao);

        assertEquals(5L, dto.contaOrigemId());
        assertEquals(6L, dto.contaDestinoId());
    }

    @Test
    void de_transferenciaSemContaDestino_deveManterDestinoNulo() {
        Transacao transacao = transacao(TipoTransacao.TRANSFERENCIA);

        ConsultaTransacaoResponse dto = ConsultaTransacaoResponse.de(transacao);

        assertEquals(5L, dto.contaOrigemId());
        assertNull(dto.contaDestinoId());
    }

    @Test
    void de_deposito_deveTerApenasDestino() {
        ConsultaTransacaoResponse dto = ConsultaTransacaoResponse.de(transacao(TipoTransacao.DEPOSITO));

        assertNull(dto.contaOrigemId());
        assertEquals(5L, dto.contaDestinoId());
    }

    @Test
    void de_saque_deveTerApenasOrigem() {
        ConsultaTransacaoResponse dto = ConsultaTransacaoResponse.de(transacao(TipoTransacao.SAQUE));

        assertEquals(5L, dto.contaOrigemId());
        assertNull(dto.contaDestinoId());
    }

    @Test
    void de_transacaoSemConta_naoDeveLancarExcecao() {
        Transacao transacao = transacao(TipoTransacao.DEPOSITO);
        transacao.setConta(null);

        ConsultaTransacaoResponse dto = ConsultaTransacaoResponse.de(transacao);

        assertNull(dto.contaOrigemId());
        assertNull(dto.contaDestinoId());
    }

    @Test
    void de_deveCopiarOsDadosDeRiscoEDeClassificacao() {
        Transacao transacao = transacao(TipoTransacao.TRANSFERENCIA);
        transacao.setContaDestino(conta(6L));
        transacao.setModalidade(Modalidade.PIX);
        transacao.setCategoria(CategoriaTransacao.MERCADO);
        transacao.setRiscoFraude(RiscoFraude.ALTO);
        transacao.setProbabilidadeFraude(0.93);

        ConsultaTransacaoResponse dto = ConsultaTransacaoResponse.de(transacao);

        assertEquals(13L, dto.id());
        assertEquals(TipoTransacao.TRANSFERENCIA, dto.tipo());
        assertEquals(new BigDecimal("50.25"), dto.valor());
        assertEquals(Modalidade.PIX, dto.modalidade());
        assertEquals(CategoriaTransacao.MERCADO, dto.categoria());
        assertEquals(DATA, dto.dataHora());
        assertEquals(StatusTransacao.SUSPEITA, dto.status());
        assertEquals(RiscoFraude.ALTO, dto.riscoFraude());
        assertEquals(0.93, dto.probabilidadeFraude());
    }

    @Test
    void de_transacaoPendenteSemAnaliseDeRisco_deveManterRiscoENulos() {
        Transacao transacao = transacao(TipoTransacao.TRANSFERENCIA);
        transacao.setContaDestino(conta(6L));
        transacao.setStatus(StatusTransacao.PENDENTE);

        ConsultaTransacaoResponse dto = ConsultaTransacaoResponse.de(transacao);

        assertEquals(StatusTransacao.PENDENTE, dto.status());
        assertNull(dto.riscoFraude());
        assertNull(dto.probabilidadeFraude());
    }
}
