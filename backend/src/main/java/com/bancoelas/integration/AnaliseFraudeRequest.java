package com.bancoelas.integration;

import java.math.BigDecimal;

// Representa os dados enviados à API Python
// para análise do risco de fraude.
public record AnaliseFraudeRequest(

        String data_hora,
        Integer idade_cliente,
        String tipo_conta,
        String tipo_transacao,
        String modalidade,
        String categoria,
        BigDecimal valor,
        BigDecimal saldo_antes,
        String destino_novo,
        Long idade_conta_destino_dias,
        Long transacoes_24h

) {
}
