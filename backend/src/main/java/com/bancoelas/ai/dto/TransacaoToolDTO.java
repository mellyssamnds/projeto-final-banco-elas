package com.bancoelas.ai.dto;

import com.bancoelas.dto.ConsultaTransacaoResponse;
import com.bancoelas.model.TipoTransacao;
import com.bancoelas.model.StatusTransacao;
import com.bancoelas.model.RiscoFraude;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransacaoToolDTO(
        TipoTransacao tipo,
        BigDecimal valor,
        LocalDateTime dataHora,
        StatusTransacao status,
        RiscoFraude riscoFraude
) {

    public static TransacaoToolDTO de(
            ConsultaTransacaoResponse transacao
    ) {
        return new TransacaoToolDTO(
                transacao.tipo(),
                transacao.valor(),
                transacao.dataHora(),
                transacao.status(),
                transacao.riscoFraude()
        );
    }
}