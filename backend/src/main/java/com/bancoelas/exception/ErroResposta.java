package com.bancoelas.exception;

import java.time.LocalDateTime;
import java.util.List;

public record ErroResposta(
        int status,
        String mensagem,
        List<String> detalhes,
        LocalDateTime dataHora
) {
}
