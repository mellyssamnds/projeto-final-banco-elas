package com.bancoelas.auth;

import com.bancoelas.exception.NaoAutorizadoException;
import com.bancoelas.model.Cliente;
import com.bancoelas.repository.ClienteRepository;
import com.bancoelas.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

@Service
public class AuthService {

    private static final String MENSAGEM = "E-mail ou senha incorretos.";

    private final ClienteRepository clienteRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final List<String> analistas;

    public AuthService(ClienteRepository clienteRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       @Value("${app.analistas:}") String analistas) {
        this.clienteRepository = clienteRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.analistas = Arrays.stream(analistas.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).map(String::toLowerCase).toList();
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Cliente cliente = clienteRepository.findFirstByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new NaoAutorizadoException(MENSAGEM));

        if (cliente.getSenhaHash() == null
                || !passwordEncoder.matches(request.senha(), cliente.getSenhaHash())) {
            throw new NaoAutorizadoException(MENSAGEM);
        }

        // E-mails listados em APP_ANALISTAS ganham o perfil ANALISTA (monitoramento)
        List<String> perfis = analistas.contains(cliente.getEmail().toLowerCase())
                ? List.of("CLIENTE", "ANALISTA") : List.of("CLIENTE");

        return new LoginResponse(
                jwtService.gerar(cliente.getId(), perfis),
                "Bearer",
                jwtService.getValidadeSegundos(),
                cliente.getId());
    }
}
