package com.bancoelas.integration;

// Representa a resposta recebida da API Python
// após a análise do risco de fraude.
public record AnaliseFraudeResponse(

        Boolean suspeita,
        Double probabilidade

) {
}
