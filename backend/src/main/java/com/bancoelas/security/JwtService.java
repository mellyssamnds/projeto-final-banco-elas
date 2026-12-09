package com.bancoelas.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

// Gera e valida tokens JWT (HS256). O segredo vem da variável de ambiente JWT_SECRET.
@Service
public class JwtService {

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final long validadeSegundos;

    public JwtService(
            @Value("${jwt.secret}") String segredo,
            @Value("${jwt.expiracao-segundos:3600}") long validadeSegundos
    ) {
        if (segredo == null || segredo.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET deve ter pelo menos 32 caracteres.");
        }
        SecretKey chave = new SecretKeySpec(segredo.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(chave));
        this.decoder = NimbusJwtDecoder.withSecretKey(chave).macAlgorithm(MacAlgorithm.HS256).build();
        this.validadeSegundos = validadeSegundos;
    }

    public String gerar(Long clienteId, List<String> perfis) {
        Instant agora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("banco-elas")
                .issuedAt(agora)
                .expiresAt(agora.plusSeconds(validadeSegundos))
                .subject(String.valueOf(clienteId))
                .claim("perfis", perfis)
                .build();
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
    }

    // Lança JwtException se o token for inválido ou estiver expirado
    public Jwt validar(String token) {
        return decoder.decode(token);
    }

    public long getValidadeSegundos() {
        return validadeSegundos;
    }
}
