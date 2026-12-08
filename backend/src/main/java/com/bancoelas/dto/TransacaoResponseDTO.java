
package com.bancoelas.dto;

import com.bancoelas.model.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransacaoResponseDTO(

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

    public static TransacaoResponseDTO de(Transacao transacao) {

        Long contaOrigemId = null;
        Long contaDestinoId = null;

        switch (transacao.getTipo()) {

            case DEPOSITO -> {
                contaDestinoId = transacao.getConta().getId();
            }

            case SAQUE -> {
                contaOrigemId = transacao.getConta().getId();
            }

            case TRANSFERENCIA -> {
                contaOrigemId = transacao.getConta().getId();
                contaDestinoId = transacao.getContaDestino().getId();
            }
        }

        return new TransacaoResponseDTO(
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
