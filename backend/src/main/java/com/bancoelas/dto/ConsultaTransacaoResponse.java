package com.bancoelas.dto;

import com.bancoelas.model.CategoriaTransacao;
import com.bancoelas.model.Modalidade;
import com.bancoelas.model.RiscoFraude;
import com.bancoelas.model.StatusTransacao;
import com.bancoelas.model.TipoTransacao;
import com.bancoelas.model.Transacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Resposta das consultas de transação (extrato, detalhe e monitoramento).
// Depósito: só tem destino. Saque: só tem origem. Transferência: tem os dois.
public record ConsultaTransacaoResponse(

        Long id,
        TipoTransacao tipo,
        Long contaOrigemId,
        Long contaDestinoId,
        BigDecimal valor,
        Modalidade modalidade,
        CategoriaTransacao categoria,
        LocalDateTime dataHora,
        StatusTransacao status,
        RiscoFraude riscoFraude,
        Double probabilidadeFraude

) {

    public static ConsultaTransacaoResponse de(Transacao transacao) {

        Long contaId = transacao.getConta() != null ? transacao.getConta().getId() : null;

        Long contaOrigemId = null;
        Long contaDestinoId = null;

        switch (transacao.getTipo()) {
            case DEPOSITO -> contaDestinoId = contaId;
            case SAQUE -> contaOrigemId = contaId;
            case TRANSFERENCIA -> {
                contaOrigemId = contaId;
                contaDestinoId = transacao.getContaDestino() != null
                        ? transacao.getContaDestino().getId()
                        : null;
            }
        }

        return new ConsultaTransacaoResponse(
                transacao.getId(),
                transacao.getTipo(),
                contaOrigemId,
                contaDestinoId,
                transacao.getValor(),
                transacao.getModalidade(),
                transacao.getCategoria(),
                transacao.getDataHora(),
                transacao.getStatus(),
                transacao.getRiscoFraude(),
                transacao.getProbabilidadeFraude()
        );
    }
}
