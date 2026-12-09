package com.bancoelas.security;

import com.bancoelas.dto.TransacaoRequestDTO;
import com.bancoelas.model.TipoTransacao;
import com.bancoelas.repository.ContaRepository;
import com.bancoelas.repository.TransacaoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AutorizacaoTest {

    @Mock
    private ContaRepository contaRepository;

    @Mock
    private TransacaoRepository transacaoRepository;

    private Autorizacao autorizacao;

    @BeforeEach
    void setUp() {
        autorizacao = new Autorizacao(contaRepository, transacaoRepository);
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    private void logarComo(Long clienteId) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(clienteId, null, List.of()));
    }

    @Test
    void semLoginNadaEPermitido() {
        assertNull(Autorizacao.clienteIdAtual());
        assertFalse(autorizacao.ehOCliente(1L));
        assertFalse(autorizacao.contaDoCliente(1L));
    }

    @Test
    void clienteSoAcessaAProprioId() {
        logarComo(5L);

        assertTrue(autorizacao.ehOCliente(5L));
        assertFalse(autorizacao.ehOCliente(6L));
    }

    @Test
    void contaPrecisaPertencerAoCliente() {
        logarComo(5L);
        when(contaRepository.existsByIdAndClienteId(10L, 5L)).thenReturn(true);
        when(contaRepository.existsByIdAndClienteId(11L, 5L)).thenReturn(false);

        assertTrue(autorizacao.contaDoCliente(10L));
        assertFalse(autorizacao.contaDoCliente(11L));
    }

    @Test
    void transferenciaExigeContaDeOrigemDoCliente() {
        logarComo(5L);
        when(contaRepository.existsByIdAndClienteId(10L, 5L)).thenReturn(true);
        when(contaRepository.existsByIdAndClienteId(99L, 5L)).thenReturn(false);

        TransacaoRequestDTO propria = new TransacaoRequestDTO(
                TipoTransacao.TRANSFERENCIA, 10L, 20L, new BigDecimal("10.00"), null, null);
        TransacaoRequestDTO alheia = new TransacaoRequestDTO(
                TipoTransacao.TRANSFERENCIA, 99L, 20L, new BigDecimal("10.00"), null, null);

        assertTrue(autorizacao.podeMovimentar(propria));
        assertFalse(autorizacao.podeMovimentar(alheia));
    }

    @Test
    void depositoExigeContaDeDestinoDoCliente() {
        logarComo(5L);
        when(contaRepository.existsByIdAndClienteId(99L, 5L)).thenReturn(false);

        TransacaoRequestDTO deposito = new TransacaoRequestDTO(
                TipoTransacao.DEPOSITO, null, 99L, new BigDecimal("10.00"), null, null);

        assertFalse(autorizacao.podeMovimentar(deposito));
    }
}
