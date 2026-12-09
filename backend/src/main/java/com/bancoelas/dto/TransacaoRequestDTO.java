
package com.bancoelas.dto;

import com.bancoelas.model.CategoriaTransacao;
import com.bancoelas.model.Modalidade;
import com.bancoelas.model.TipoTransacao;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record TransacaoRequestDTO(

        @NotNull(message = "Tipo de transação é obrigatório.")
        TipoTransacao tipo,

        @Positive(message = "ID da conta de origem deve ser positivo.")
        Long contaOrigemId,

        @Positive(message = "ID da conta de destino deve ser positivo.")
        Long contaDestinoId,

        @NotNull(message = "Valor é obrigatório.")
        @Positive(message = "Valor deve ser maior que zero.")
        @Digits(integer = 13, fraction = 2,
                message = "Valor deve possuir até 13 dígitos inteiros e 2 casas decimais.")
        BigDecimal valor,

        Modalidade modalidade,

        CategoriaTransacao categoria

) {
}
