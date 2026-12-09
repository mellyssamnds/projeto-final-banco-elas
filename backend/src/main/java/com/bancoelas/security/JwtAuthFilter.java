package com.bancoelas.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

// Lê "Authorization: Bearer <token>", valida e deixa o id do cliente (Long) como principal.
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String cabecalho = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (cabecalho != null && cabecalho.startsWith("Bearer ")) {
            try {
                Jwt jwt = jwtService.validar(cabecalho.substring(7));
                Long clienteId = Long.valueOf(jwt.getSubject());
                List<String> perfis = jwt.getClaimAsStringList("perfis");
                List<GrantedAuthority> autoridades = (perfis == null ? List.<String>of() : perfis).stream()
                        .map(p -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + p))
                        .toList();
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(clienteId, null, autoridades));
            } catch (JwtException | IllegalArgumentException e) {
                // Token inválido ou expirado: segue sem autenticação e a API responde 401
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
