package com.bancoelas.dto;

// Dados do card "Monitoramento inteligente" do front.
// Conta apenas as transações iniciadas pela conta (origem de saque/transferência ou titular do depósito).
public record ConsultaTransacaoResumoResponse(

        Long contaId,
        long aprovadas,
        long emAnalise,
        long suspeitas

) {
}
