package com.bancoelas.dto;

import com.bancoelas.model.TipoConta;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ContaRequest(

        @NotNull(message = "ID da cliente é obrigatório.")
        //impede que sejam informados IDs negativos ou iguais a zero
        @Positive(message = "ID da cliente deve ser positivo.")
        Long clienteId,

        @NotNull(message = "Tipo da conta é obrigatório.")
        TipoConta tipo

) {
}