package com.bancoelas.dto;

import com.bancoelas.model.CategoriaTransacao;
import com.bancoelas.model.Modalidade;
import com.bancoelas.model.RiscoFraude;
import com.bancoelas.model.StatusTransacao;
import com.bancoelas.model.TipoTransacao;
import com.bancoelas.model.Transacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ConsultaTransacaoResponse(

        Long id,
        TipoTransacao tipo,
        Long contaOrigemId,
        Long contaDestinoId,
        String contaOrigemNumero,
        String contaDestinoNumero,
        BigDecimal valor,
        Modalidade modalidade,
        CategoriaTransacao categoria,
        LocalDateTime dataHora,
        StatusTransacao status,
        RiscoFraude riscoFraude,
        Double probabilidadeFraude

) {

    public static ConsultaTransacaoResponse de(Transacao transacao) {

        Long contaId = transacao.getConta() != null
                ? transacao.getConta().getId()
                : null;

        String numeroConta = transacao.getConta() != null
                ? transacao.getConta().getNumeroConta()
                : null;

        Long contaOrigemId = null;
        Long contaDestinoId = null;

        String contaOrigemNumero = null;
        String contaDestinoNumero = null;

        switch (transacao.getTipo()) {

            case DEPOSITO -> {
                contaDestinoId = contaId;
                contaDestinoNumero = numeroConta;
            }

            case SAQUE -> {
                contaOrigemId = contaId;
                contaOrigemNumero = numeroConta;
            }

            case TRANSFERENCIA -> {
                contaOrigemId = contaId;
                contaOrigemNumero = numeroConta;

                if (transacao.getContaDestino() != null) {
                    contaDestinoId = transacao.getContaDestino().getId();

                    contaDestinoNumero =
                            transacao.getContaDestino().getNumeroConta();
                }
            }
        }

        return new ConsultaTransacaoResponse(
                transacao.getId(),
                transacao.getTipo(),
                contaOrigemId,
                contaDestinoId,
                contaOrigemNumero,
                contaDestinoNumero,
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