package com.bancoelas.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ChatRequestDTO(

        @Size(max = 100)
        String conversationId,

        @NotNull(message = "O ID da conta é obrigatório.")
        @Positive(message = "O ID da conta deve ser positivo.")
        Long contaId,

        @NotBlank
        @Size(max = 2000)
        String message

) {}