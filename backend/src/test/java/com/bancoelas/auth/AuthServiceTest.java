package com.bancoelas.auth;

import com.bancoelas.exception.NaoAutorizadoException;
import com.bancoelas.model.Cliente;
import com.bancoelas.repository.ClienteRepository;
import com.bancoelas.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private ClienteRepository clienteRepository;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final JwtService jwtService =
            new JwtService("segredo-de-teste-com-mais-de-32-caracteres-0123", 3600);

    private AuthService authService;
    private Cliente cliente;

    @BeforeEach
    void setUp() {
        authService = new AuthService(clienteRepository, encoder, jwtService, "");
        cliente = new Cliente();
        cliente.setId(3L);
        cliente.setEmail("maria@example.com");
        cliente.setSenhaHash(encoder.encode("senha123"));
    }

    @Test
    void loginComCredenciaisCorretasDevolveToken() {
        when(clienteRepository.findFirstByEmailIgnoreCase("maria@example.com"))
                .thenReturn(Optional.of(cliente));

        LoginResponse resposta = authService.login(new LoginRequest("maria@example.com", "senha123"));

        assertNotNull(resposta.token());
        assertEquals("Bearer", resposta.tipo());
        assertEquals(3L, resposta.clienteId());
    }

    @Test
    void senhaErradaGera401() {
        when(clienteRepository.findFirstByEmailIgnoreCase("maria@example.com"))
                .thenReturn(Optional.of(cliente));

        assertThrows(NaoAutorizadoException.class,
                () -> authService.login(new LoginRequest("maria@example.com", "errada")));
    }

    @Test
    void emailInexistenteGera401() {
        when(clienteRepository.findFirstByEmailIgnoreCase("x@example.com")).thenReturn(Optional.empty());

        assertThrows(NaoAutorizadoException.class,
                () -> authService.login(new LoginRequest("x@example.com", "senha123")));
    }

    @Test
    void clienteAntigoSemSenhaNaoEntra() {
        cliente.setSenhaHash(null);
        when(clienteRepository.findFirstByEmailIgnoreCase("maria@example.com"))
                .thenReturn(Optional.of(cliente));

        assertThrows(NaoAutorizadoException.class,
                () -> authService.login(new LoginRequest("maria@example.com", "senha123")));
    }
}
