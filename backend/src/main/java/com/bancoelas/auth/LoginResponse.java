package com.bancoelas.auth;

public record LoginResponse(
        String token,
        String tipo,
        long expiraEmSegundos,
        Long clienteId
) {
}
