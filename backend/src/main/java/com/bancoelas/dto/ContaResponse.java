package com.bancoelas.dto;

import com.bancoelas.model.Conta;
import com.bancoelas.model.TipoConta;
import com.bancoelas.model.StatusConta;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ContaResponse(

        Long id,
        Long clienteId,
        String numeroConta,
        BigDecimal saldo,
        TipoConta tipo,
        BigDecimal limiteChequeEspecial,
        StatusConta status,
        LocalDate dataAbertura

) {

    // Converte a entidade Conta em DTO de resposta
    public static ContaResponse de(Conta conta) {
        return new ContaResponse(
                conta.getId(),
                conta.getCliente().getId(),
                conta.getNumeroConta(),
                conta.getSaldo(),
                conta.getTipo(),
                conta.getLimiteChequeEspecial(),
                conta.getStatus(),
                conta.getDataAbertura()
        );
    }
}