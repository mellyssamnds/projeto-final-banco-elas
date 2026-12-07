
package com.bancoelas.service;

import com.bancoelas.dto.TransacaoRequestDTO;
import com.bancoelas.dto.TransacaoResponseDTO;
import com.bancoelas.exception.RegraNegocioException;
import com.bancoelas.model.*;
import com.bancoelas.repository.ContaRepository;
import com.bancoelas.repository.TransacaoRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TransacaoServiceTest {

    @Mock
    private ContaRepository contaRepository;

    @Mock
    private TransacaoRepository transacaoRepository;

    @InjectMocks
    private TransacaoService transacaoService;

    private Conta contaOrigem;
    private Conta contaDestino;

    @BeforeEach
    void setUp() {

        contaOrigem = new Conta();
        contaOrigem.setId(1L);
        contaOrigem.setTipo(TipoConta.CORRENTE);
        contaOrigem.setStatus(StatusConta.ATIVA);
        contaOrigem.setSaldo(new BigDecimal("1000.00"));
        contaOrigem.setLimiteChequeEspecial(
                new BigDecimal("500.00"));

        contaDestino = new Conta();
        contaDestino.setId(2L);
        contaDestino.setTipo(TipoConta.POUPANCA);
        contaDestino.setStatus(StatusConta.ATIVA);
        contaDestino.setSaldo(new BigDecimal("200.00"));
        contaDestino.setLimiteChequeEspecial(
                BigDecimal.ZERO);
    }

    // Teste 1 - Realizar depósito com sucesso
    @Test
    void deveRealizarDepositoComSucesso() {

        // Arrange - Preparação
        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.DEPOSITO,
                        null,
                        2L,
                        new BigDecimal("300.00"),
                        null,
                        null
                );

        when(contaRepository.findById(2L))
                .thenReturn(Optional.of(contaDestino));

        when(transacaoRepository.save(any(Transacao.class)))
                .thenAnswer(invocation -> {
                    Transacao transacao =
                            invocation.getArgument(0);

                    transacao.setId(1L);

                    return transacao;
                });

        // Act - Execução
        TransacaoResponseDTO response =
                transacaoService.realizar(request);

        // Assert - Validação
        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals(TipoTransacao.DEPOSITO, response.tipo());
        assertEquals(StatusTransacao.APROVADA, response.status());
        assertEquals(2L, response.contaDestinoId());
        assertNull(response.contaOrigemId());

        assertEquals(
                new BigDecimal("500.00"),
                contaDestino.getSaldo()
        );

        assertEquals(
                new BigDecimal("300.00"),
                response.valor()
        );

        assertEquals(Modalidade.NAO_SE_APLICA,
                response.modalidade());

        assertEquals(CategoriaTransacao.DEPOSITO,
                response.categoria());

        assertNull(response.riscoFraude());
        assertNull(response.probabilidadeFraude());

        verify(contaRepository).findById(2L);

        verify(transacaoRepository)
                .save(any(Transacao.class));
    }

    // Teste 2 - RN03: Impedir depósito com valor zero
    @Test
    void deveImpedirDepositoComValorZero() {

        // Arrange - Preparação
        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.DEPOSITO,
                        null,
                        2L,
                        BigDecimal.ZERO,
                        null,
                        null
                );

        // Act e Assert - Execução e validação
        assertThrows(
                RegraNegocioException.class,
                () -> transacaoService.realizar(request)
        );

        assertEquals(
                new BigDecimal("200.00"),
                contaDestino.getSaldo()
        );

        verifyNoInteractions(contaRepository);
        verifyNoInteractions(transacaoRepository);
    }

    // Teste 3 - RN03: Impedir depósito com valor negativo
    @Test
    void deveImpedirDepositoComValorNegativo() {

        // Arrange - Preparação
        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.DEPOSITO,
                        null,
                        2L,
                        new BigDecimal("-100.00"),
                        null,
                        null
                );

        // Act e Assert - Execução e validação
        assertThrows(
                RegraNegocioException.class,
                () -> transacaoService.realizar(request)
        );

        assertEquals(
                new BigDecimal("200.00"),
                contaDestino.getSaldo()
        );

        verifyNoInteractions(contaRepository);
        verifyNoInteractions(transacaoRepository);
    }


    // Teste 4 - Realizar saque com saldo suficiente
    @Test
    void deveRealizarSaqueComSaldoSuficiente() {

        // Arrange - Preparação
        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.SAQUE,
                        1L,
                        null,
                        new BigDecimal("300.00"),
                        null,
                        null
                );

        when(contaRepository.findById(1L))
                .thenReturn(Optional.of(contaOrigem));

        when(transacaoRepository.save(any(Transacao.class)))
                .thenAnswer(invocation -> {
                    Transacao transacao = invocation.getArgument(0);
                    transacao.setId(1L);
                    return transacao;
                });

        // Act - Execução
        TransacaoResponseDTO response =
                transacaoService.realizar(request);

        // Assert - Validação
        assertNotNull(response);
        assertEquals(TipoTransacao.SAQUE, response.tipo());
        assertEquals(StatusTransacao.APROVADA, response.status());
        assertEquals(1L, response.contaOrigemId());
        assertNull(response.contaDestinoId());

        assertEquals(
                new BigDecimal("700.00"),
                contaOrigem.getSaldo()
        );

        assertEquals(Modalidade.NAO_SE_APLICA,
                response.modalidade());

        assertNull(response.riscoFraude());
        assertNull(response.probabilidadeFraude());

        verify(contaRepository).findById(1L);

        verify(transacaoRepository)
                .save(any(Transacao.class));
    }


    // Teste 5 - RN04: Permitir uso do cheque especial
    @Test
    void devePermitirSaqueUtilizandoChequeEspecial() {

        // Arrange - Preparação
        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.SAQUE,
                        1L,
                        null,
                        new BigDecimal("1200.00"),
                        null,
                        null
                );

        when(contaRepository.findById(1L))
                .thenReturn(Optional.of(contaOrigem));

        when(transacaoRepository.save(any(Transacao.class)))
                .thenAnswer(invocation -> {
                    Transacao transacao = invocation.getArgument(0);
                    transacao.setId(1L);
                    return transacao;
                });

        // Act - Execução
        TransacaoResponseDTO response =
                transacaoService.realizar(request);

        // Assert - Validação
        assertEquals(StatusTransacao.APROVADA, response.status());

        assertEquals(
                new BigDecimal("-200.00"),
                contaOrigem.getSaldo()
        );

        assertEquals(
                new BigDecimal("500.00"),
                contaOrigem.getLimiteChequeEspecial()
        );

        verify(contaRepository).findById(1L);

        verify(transacaoRepository)
                .save(any(Transacao.class));
    }


    // Teste 6 - RN04: Impedir saque acima do limite disponível
    @Test
    void deveImpedirSaqueAcimaDoLimiteDisponivel() {

        // Arrange - Preparação
        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.SAQUE,
                        1L,
                        null,
                        new BigDecimal("1600.00"),
                        null,
                        null
                );

        when(contaRepository.findById(1L))
                .thenReturn(Optional.of(contaOrigem));

        // Act e Assert - Execução e validação
        RegraNegocioException exception = assertThrows(
                RegraNegocioException.class,
                () -> transacaoService.realizar(request)
        );

        assertEquals(
                "Saldo insuficiente.",
                exception.getMessage()
        );

        assertEquals(
                new BigDecimal("1000.00"),
                contaOrigem.getSaldo()
        );

        verify(contaRepository).findById(1L);

        verify(transacaoRepository, never())
                .save(any(Transacao.class));
    }


    // Teste 7 - RN04: Impedir saque em poupança sem saldo suficiente
    @Test
    void deveImpedirSaqueEmPoupancaComSaldoInsuficiente() {

        // Arrange - Preparação
        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.SAQUE,
                        2L,
                        null,
                        new BigDecimal("300.00"),
                        null,
                        null
                );

        when(contaRepository.findById(2L))
                .thenReturn(Optional.of(contaDestino));

        // Act e Assert - Execução e validação
        RegraNegocioException exception = assertThrows(
                RegraNegocioException.class,
                () -> transacaoService.realizar(request)
        );

        assertEquals(
                "Saldo insuficiente.",
                exception.getMessage()
        );

        assertEquals(
                new BigDecimal("200.00"),
                contaDestino.getSaldo()
        );

        verify(contaRepository).findById(2L);

        verify(transacaoRepository, never())
                .save(any(Transacao.class));
    }

}
