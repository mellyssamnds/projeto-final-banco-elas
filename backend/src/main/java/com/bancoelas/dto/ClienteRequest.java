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
        LocalDate dataNascimento,

        @NotBlank(message = "Senha é obrigatória.")
        @Size(min = 6, max = 72, message = "Senha deve ter de 6 a 72 caracteres.")
        String senha
) {
    // Construtor sem senha, mantido para os testes e usos que não precisam de login
    public ClienteRequest(String nome, String cpf, String email, LocalDate dataNascimento) {
        this(nome, cpf, email, dataNascimento, null);
    }
}
