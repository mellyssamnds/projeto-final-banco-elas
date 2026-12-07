package com.bancoelas.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequestDTO(

        @Size(max = 100)
        String conversationId,

        @NotBlank(message = "A mensagem é obrigatória.")
        @Size(
                max = 2000,
                message = "A mensagem deve ter até 2000 caracteres."
        )
        String message

) {
}