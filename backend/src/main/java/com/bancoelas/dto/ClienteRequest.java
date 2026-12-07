package com.bancoelas.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record ClienteRequest(

        @NotBlank(message = "Nome é obrigatório.")
        String nome,

        @NotBlank(message = "CPF é obrigatório.")
        @Pattern(regexp = "\\d{11}", message = "CPF deve ter 11 dígitos, só números.")
        String cpf,

        @NotBlank(message = "E-mail é obrigatório.")
        @Email(message = "E-mail inválido.")
        String email,

        @NotNull(message = "Data de nascimento é obrigatória.")
        @Past(message = "Data de nascimento deve ficar no passado.")
        LocalDate dataNascimento
) {
}
