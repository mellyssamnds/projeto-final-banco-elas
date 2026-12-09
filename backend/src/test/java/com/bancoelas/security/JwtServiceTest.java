package com.bancoelas.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String SEGREDO = "segredo-de-teste-com-mais-de-32-caracteres-0123";

    @Test
    void geraEValidaToken() {
        JwtService service = new JwtService(SEGREDO, 3600);

        Jwt jwt = service.validar(service.gerar(7L, List.of("CLIENTE")));

        assertEquals("7", jwt.getSubject());
        assertEquals(List.of("CLIENTE"), jwt.getClaimAsStringList("perfis"));
    }

    @Test
    void rejeitaTokenAdulterado() {
        JwtService service = new JwtService(SEGREDO, 3600);
        String token = service.gerar(7L, List.of("CLIENTE"));

        assertThrows(JwtException.class, () -> service.validar(token + "x"));
    }

    @Test
    void rejeitaTokenAssinadoComOutroSegredo() {
        JwtService outro = new JwtService("outro-segredo-de-teste-com-mais-de-32-caracteres", 3600);
        JwtService service = new JwtService(SEGREDO, 3600);

        assertThrows(JwtException.class, () -> service.validar(outro.gerar(7L, List.of("CLIENTE"))));
    }

    @Test
    void rejeitaSegredoCurto() {
        assertThrows(IllegalStateException.class, () -> new JwtService("curto", 3600));
    }
}
