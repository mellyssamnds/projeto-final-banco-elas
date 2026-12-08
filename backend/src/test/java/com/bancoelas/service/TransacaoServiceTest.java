package com.bancoelas.service;

import com.bancoelas.dto.TransacaoRequestDTO;
import com.bancoelas.dto.TransacaoResponseDTO;

import com.bancoelas.exception.NaoEncontradoException;
import com.bancoelas.exception.RegraNegocioException;

import com.bancoelas.integration.AnaliseFraudeClient;
import com.bancoelas.integration.AnaliseFraudeRequest;
import com.bancoelas.integration.AnaliseFraudeResponse;

import com.bancoelas.model.*;
import com.bancoelas.repository.TransacaoRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TransacaoServiceTest {

    @Mock
    private ContaService contaService;

    @Mock
    private TransacaoRepository transacaoRepository;

    @Mock
    private AnaliseFraudeClient analiseFraudeClient;

    @InjectMocks
    private TransacaoService transacaoService;

    private Conta contaOrigem;
    private Conta contaDestino;

    @BeforeEach
    void setUp() {

        LocalDate hoje = LocalDate.now();

        Cliente clienteOrigem = new Cliente();
        clienteOrigem.setId(1L);
        clienteOrigem.setDataNascimento(
                hoje.minusYears(39));

        Cliente clienteDestino = new Cliente();
        clienteDestino.setId(2L);
        clienteDestino.setDataNascimento(
                hoje.minusYears(35));

        contaOrigem = new Conta();
        contaOrigem.setId(1L);
        contaOrigem.setCliente(clienteOrigem);
        contaOrigem.setTipo(TipoConta.CORRENTE);
        contaOrigem.setStatus(StatusConta.ATIVA);
        contaOrigem.setSaldo(new BigDecimal("1000.00"));
        contaOrigem.setLimiteChequeEspecial(
                new BigDecimal("500.00"));
        contaOrigem.setDataAbertura(
                hoje.minusDays(365));

        contaDestino = new Conta();
        contaDestino.setId(2L);
        contaDestino.setCliente(clienteDestino);
        contaDestino.setTipo(TipoConta.POUPANCA);
        contaDestino.setStatus(StatusConta.ATIVA);
        contaDestino.setSaldo(new BigDecimal("200.00"));
        contaDestino.setLimiteChequeEspecial(
                BigDecimal.ZERO);
        contaDestino.setDataAbertura(
                hoje.minusDays(100));
    }

    // Método auxiliar: simula a persistência da transação.

    private void simularPersistencia() {

        when(transacaoRepository.save(any(Transacao.class)))
                .thenAnswer(invocation -> {

                    Transacao transacao =
                            invocation.getArgument(0);

                    transacao.setId(1L);

                    return transacao;
                });
    }

    // Método auxiliar: prepara as duas contas
    // para os testes de transferência.

    private void simularBuscaDasContas() {

        when(contaService.buscarContaAtivaComBloqueio(1L))
                .thenReturn(contaOrigem);

        when(contaService.buscarContaAtivaComBloqueio(2L))
                .thenReturn(contaDestino);
    }

    // TU01 - Realizar depósito com sucesso.

    @Test
    void deveRealizarDepositoComSucesso() {

        // Arrange
        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.DEPOSITO,
                        null,
                        2L,
                        new BigDecimal("300.00"),
                        null,
                        null
                );

        when(contaService.buscarContaAtivaComBloqueio(2L))
                .thenReturn(contaDestino);

        simularPersistencia();

        // Act
        TransacaoResponseDTO response =
                transacaoService.realizar(request);

        // Assert
        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals(TipoTransacao.DEPOSITO, response.tipo());
        assertEquals(StatusTransacao.APROVADA, response.status());
        assertEquals(2L, response.contaDestinoId());
        assertNull(response.contaOrigemId());

        assertEquals(
                new BigDecimal("500.00"),
                contaDestino.getSaldo());

        assertEquals(
                new BigDecimal("300.00"),
                response.valor());

        assertEquals(
                Modalidade.NAO_SE_APLICA,
                response.modalidade());

        assertEquals(
                CategoriaTransacao.DEPOSITO,
                response.categoria());

        assertNull(response.riscoFraude());
        assertNull(response.probabilidadeFraude());

        verify(contaService)
                .buscarContaAtivaComBloqueio(2L);

        verify(transacaoRepository)
                .save(any(Transacao.class));

        verifyNoInteractions(analiseFraudeClient);
    }

    // TU02 - RN03: Impedir depósito com valor zero.

    @Test
    void deveImpedirDepositoComValorZero() {

        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.DEPOSITO,
                        null,
                        2L,
                        BigDecimal.ZERO,
                        null,
                        null
                );

        assertThrows(
                RegraNegocioException.class,
                () -> transacaoService.realizar(request));

        assertEquals(
                new BigDecimal("200.00"),
                contaDestino.getSaldo());

        verifyNoInteractions(
                contaService,
                transacaoRepository,
                analiseFraudeClient);
    }

    // TU03 - RN03: Impedir depósito com valor negativo.

    @Test
    void deveImpedirDepositoComValorNegativo() {

        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.DEPOSITO,
                        null,
                        2L,
                        new BigDecimal("-100.00"),
                        null,
                        null
                );

        assertThrows(
                RegraNegocioException.class,
                () -> transacaoService.realizar(request));

        assertEquals(
                new BigDecimal("200.00"),
                contaDestino.getSaldo());

        verifyNoInteractions(
                contaService,
                transacaoRepository,
                analiseFraudeClient);
    }

    // TU04 - Realizar saque com saldo suficiente.

    @Test
    void deveRealizarSaqueComSaldoSuficiente() {

        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.SAQUE,
                        1L,
                        null,
                        new BigDecimal("300.00"),
                        null,
                        null
                );

        when(contaService.buscarContaAtivaComBloqueio(1L))
                .thenReturn(contaOrigem);

        simularPersistencia();

        TransacaoResponseDTO response =
                transacaoService.realizar(request);

        assertNotNull(response);
        assertEquals(TipoTransacao.SAQUE, response.tipo());
        assertEquals(StatusTransacao.APROVADA, response.status());
        assertEquals(1L, response.contaOrigemId());
        assertNull(response.contaDestinoId());

        assertEquals(
                new BigDecimal("700.00"),
                contaOrigem.getSaldo());

        assertEquals(
                Modalidade.NAO_SE_APLICA,
                response.modalidade());

        assertNull(response.riscoFraude());
        assertNull(response.probabilidadeFraude());

        verify(contaService)
                .buscarContaAtivaComBloqueio(1L);

        verify(transacaoRepository)
                .save(any(Transacao.class));

        verifyNoInteractions(analiseFraudeClient);
    }

    // TU05 - RN04: Permitir uso do cheque especial.

    @Test
    void devePermitirSaqueUtilizandoChequeEspecial() {

        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.SAQUE,
                        1L,
                        null,
                        new BigDecimal("1200.00"),
                        null,
                        null
                );

        when(contaService.buscarContaAtivaComBloqueio(1L))
                .thenReturn(contaOrigem);

        simularPersistencia();

        TransacaoResponseDTO response =
                transacaoService.realizar(request);

        assertEquals(
                StatusTransacao.APROVADA,
                response.status());

        assertEquals(
                new BigDecimal("-200.00"),
                contaOrigem.getSaldo());

        assertEquals(
                new BigDecimal("500.00"),
                contaOrigem.getLimiteChequeEspecial());

        verify(contaService)
                .buscarContaAtivaComBloqueio(1L);

        verify(transacaoRepository)
                .save(any(Transacao.class));

        verifyNoInteractions(analiseFraudeClient);
    }

    // TU06 - RN04: Impedir saque acima do limite disponível.

    @Test
    void deveImpedirSaqueAcimaDoLimiteDisponivel() {

        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.SAQUE,
                        1L,
                        null,
                        new BigDecimal("1600.00"),
                        null,
                        null
                );

        when(contaService.buscarContaAtivaComBloqueio(1L))
                .thenReturn(contaOrigem);

        RegraNegocioException exception = assertThrows(
                RegraNegocioException.class,
                () -> transacaoService.realizar(request));

        assertEquals(
                "Saldo insuficiente.",
                exception.getMessage());

        assertEquals(
                new BigDecimal("1000.00"),
                contaOrigem.getSaldo());

        verify(contaService)
                .buscarContaAtivaComBloqueio(1L);

        verifyNoInteractions(
                transacaoRepository,
                analiseFraudeClient);
    }

    // TU07 - RN04: Impedir saque em poupança
    // sem saldo suficiente.

    @Test
    void deveImpedirSaqueEmPoupancaComSaldoInsuficiente() {

        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.SAQUE,
                        2L,
                        null,
                        new BigDecimal("300.00"),
                        null,
                        null
                );

        when(contaService.buscarContaAtivaComBloqueio(2L))
                .thenReturn(contaDestino);

        RegraNegocioException exception = assertThrows(
                RegraNegocioException.class,
                () -> transacaoService.realizar(request));

        assertEquals(
                "Saldo insuficiente.",
                exception.getMessage());

        assertEquals(
                new BigDecimal("200.00"),
                contaDestino.getSaldo());

        verify(contaService)
                .buscarContaAtivaComBloqueio(2L);

        verifyNoInteractions(
                transacaoRepository,
                analiseFraudeClient);
    }

    // TU08 - RN05: Transferência com risco baixo.

    @Test
    void deveAprovarTransferenciaComRiscoBaixo() {

        // Arrange
        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.TRANSFERENCIA,
                        1L,
                        2L,
                        new BigDecimal("150.00"),
                        Modalidade.PIX,
                        CategoriaTransacao.FAMILIA
                );

        simularBuscaDasContas();
        simularPersistencia();

        when(analiseFraudeClient.analisarRisco(
                any(AnaliseFraudeRequest.class)))
                .thenReturn(Optional.of(
                        new AnaliseFraudeResponse(false, 0.002)));

        // Act
        TransacaoResponseDTO response =
                transacaoService.realizar(request);

        // Assert
        assertEquals(
                TipoTransacao.TRANSFERENCIA,
                response.tipo());

        assertEquals(
                StatusTransacao.APROVADA,
                response.status());

        assertEquals(RiscoFraude.BAIXO, response.riscoFraude());
        assertEquals(Double.valueOf(0.002), response.probabilidadeFraude());

        assertEquals(1L, response.contaOrigemId());
        assertEquals(2L, response.contaDestinoId());
        assertEquals(Modalidade.PIX, response.modalidade());
        assertEquals(CategoriaTransacao.FAMILIA, response.categoria());

        assertEquals(
                new BigDecimal("850.00"),
                contaOrigem.getSaldo());

        assertEquals(
                new BigDecimal("350.00"),
                contaDestino.getSaldo());

        InOrder ordem = inOrder(
                analiseFraudeClient,
                transacaoRepository);

        ordem.verify(analiseFraudeClient)
                .analisarRisco(any(AnaliseFraudeRequest.class));

        ordem.verify(transacaoRepository)
                .save(any(Transacao.class));
    }

    // TU09 - RN05: Transferência com risco médio.

    @Test
    void deveEfetivarTransferenciaComRiscoMedio() {

        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.TRANSFERENCIA,
                        1L,
                        2L,
                        new BigDecimal("150.00"),
                        Modalidade.PIX,
                        CategoriaTransacao.FAMILIA
                );

        simularBuscaDasContas();
        simularPersistencia();

        when(analiseFraudeClient.analisarRisco(
                any(AnaliseFraudeRequest.class)))
                .thenReturn(Optional.of(
                        new AnaliseFraudeResponse(true, 0.65)));

        TransacaoResponseDTO response =
                transacaoService.realizar(request);

        assertEquals(
                StatusTransacao.EM_ANALISE,
                response.status());

        assertEquals(RiscoFraude.MEDIO, response.riscoFraude());
        assertEquals(Double.valueOf(0.65), response.probabilidadeFraude());

        assertEquals(
                new BigDecimal("850.00"),
                contaOrigem.getSaldo());

        assertEquals(
                new BigDecimal("350.00"),
                contaDestino.getSaldo());

        verify(analiseFraudeClient)
                .analisarRisco(any(AnaliseFraudeRequest.class));

        verify(transacaoRepository)
                .save(any(Transacao.class));
    }

    // TU10 - RN05: Transferência com risco alto.

    @Test
    void deveRegistrarTransferenciaSuspeitaSemMovimentarSaldo() {

        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.TRANSFERENCIA,
                        1L,
                        2L,
                        new BigDecimal("150.00"),
                        Modalidade.PIX,
                        CategoriaTransacao.OUTROS
                );

        simularBuscaDasContas();
        simularPersistencia();

        when(analiseFraudeClient.analisarRisco(
                any(AnaliseFraudeRequest.class)))
                .thenReturn(Optional.of(
                        new AnaliseFraudeResponse(true, 0.947)));

        TransacaoResponseDTO response =
                transacaoService.realizar(request);

        assertEquals(
                StatusTransacao.SUSPEITA,
                response.status());

        assertEquals(RiscoFraude.ALTO, response.riscoFraude());
        assertEquals(Double.valueOf(0.947), response.probabilidadeFraude());

        assertEquals(
                new BigDecimal("1000.00"),
                contaOrigem.getSaldo());

        assertEquals(
                new BigDecimal("200.00"),
                contaDestino.getSaldo());

        verify(analiseFraudeClient)
                .analisarRisco(any(AnaliseFraudeRequest.class));

        verify(transacaoRepository)
                .save(any(Transacao.class));
    }

    // TU11 - RN05: Detector de fraudes indisponível.

    @Test
    void deveRegistrarTransferenciaPendenteQuandoDetectorIndisponivel() {

        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.TRANSFERENCIA,
                        1L,
                        2L,
                        new BigDecimal("150.00"),
                        Modalidade.PIX,
                        CategoriaTransacao.FAMILIA
                );

        simularBuscaDasContas();
        simularPersistencia();

        when(analiseFraudeClient.analisarRisco(
                any(AnaliseFraudeRequest.class)))
                .thenReturn(Optional.empty());

        TransacaoResponseDTO response =
                transacaoService.realizar(request);

        assertEquals(
                StatusTransacao.PENDENTE,
                response.status());

        assertNull(response.riscoFraude());
        assertNull(response.probabilidadeFraude());

        assertEquals(
                new BigDecimal("1000.00"),
                contaOrigem.getSaldo());

        assertEquals(
                new BigDecimal("200.00"),
                contaDestino.getSaldo());

        verify(analiseFraudeClient)
                .analisarRisco(any(AnaliseFraudeRequest.class));

        verify(transacaoRepository)
                .save(any(Transacao.class));
    }

    // TU12 - Impedir transferência para a mesma conta.

    @Test
    void deveImpedirTransferenciaParaMesmaConta() {

        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.TRANSFERENCIA,
                        1L,
                        1L,
                        new BigDecimal("150.00"),
                        Modalidade.PIX,
                        CategoriaTransacao.FAMILIA
                );

        RegraNegocioException exception = assertThrows(
                RegraNegocioException.class,
                () -> transacaoService.realizar(request));

        assertEquals(
                "As contas de origem e destino devem ser diferentes.",
                exception.getMessage());

        assertEquals(
                new BigDecimal("1000.00"),
                contaOrigem.getSaldo());

        verifyNoInteractions(
                contaService,
                transacaoRepository,
                analiseFraudeClient);
    }

    // TU13 - RN04: Impedir transferência
    // com saldo insuficiente.

    @Test
    void deveImpedirTransferenciaComSaldoInsuficiente() {

        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.TRANSFERENCIA,
                        1L,
                        2L,
                        new BigDecimal("1600.00"),
                        Modalidade.PIX,
                        CategoriaTransacao.FAMILIA
                );

        simularBuscaDasContas();

        RegraNegocioException exception = assertThrows(
                RegraNegocioException.class,
                () -> transacaoService.realizar(request));

        assertEquals(
                "Saldo insuficiente.",
                exception.getMessage());

        assertEquals(
                new BigDecimal("1000.00"),
                contaOrigem.getSaldo());

        assertEquals(
                new BigDecimal("200.00"),
                contaDestino.getSaldo());

        verifyNoInteractions(
                transacaoRepository,
                analiseFraudeClient);
    }

    // TU14 - Impedir transferência envolvendo conta bloqueada.

    @Test
    void deveImpedirTransferenciaComContaBloqueada() {

        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.TRANSFERENCIA,
                        1L,
                        2L,
                        new BigDecimal("150.00"),
                        Modalidade.PIX,
                        CategoriaTransacao.FAMILIA
                );

        when(contaService.buscarContaAtivaComBloqueio(1L))
                .thenReturn(contaOrigem);

        when(contaService.buscarContaAtivaComBloqueio(2L))
                .thenThrow(new RegraNegocioException(
                        "A conta está bloqueada."));

        RegraNegocioException exception = assertThrows(
                RegraNegocioException.class,
                () -> transacaoService.realizar(request));

        assertEquals(
                "A conta está bloqueada.",
                exception.getMessage());

        assertEquals(
                new BigDecimal("1000.00"),
                contaOrigem.getSaldo());

        assertEquals(
                new BigDecimal("200.00"),
                contaDestino.getSaldo());

        verifyNoInteractions(
                transacaoRepository,
                analiseFraudeClient);
    }

    // TU15 - Impedir transferência para conta inexistente.

    @Test
    void deveImpedirTransferenciaComContaInexistente() {

        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.TRANSFERENCIA,
                        1L,
                        99L,
                        new BigDecimal("150.00"),
                        Modalidade.PIX,
                        CategoriaTransacao.FAMILIA
                );

        when(contaService.buscarContaAtivaComBloqueio(1L))
                .thenReturn(contaOrigem);

        when(contaService.buscarContaAtivaComBloqueio(99L))
                .thenThrow(new NaoEncontradoException(
                        "Conta não encontrada."));

        NaoEncontradoException exception = assertThrows(
                NaoEncontradoException.class,
                () -> transacaoService.realizar(request));

        assertEquals(
                "Conta não encontrada.",
                exception.getMessage());

        assertEquals(
                new BigDecimal("1000.00"),
                contaOrigem.getSaldo());

        verifyNoInteractions(
                transacaoRepository,
                analiseFraudeClient);
    }

    // TU16 - Adquirir bloqueios em ordem crescente de ID.

    @Test
    void deveAdquirirBloqueiosEmOrdemCrescenteDeId() {

        // Transferência em sentido inverso:
        // conta 2 para conta 1.

        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.TRANSFERENCIA,
                        2L,
                        1L,
                        new BigDecimal("100.00"),
                        Modalidade.PIX,
                        CategoriaTransacao.FAMILIA
                );

        simularBuscaDasContas();
        simularPersistencia();

        when(analiseFraudeClient.analisarRisco(
                any(AnaliseFraudeRequest.class)))
                .thenReturn(Optional.of(
                        new AnaliseFraudeResponse(false, 0.10)));

        TransacaoResponseDTO response =
                transacaoService.realizar(request);

        InOrder ordem = inOrder(contaService);

        ordem.verify(contaService)
                .buscarContaAtivaComBloqueio(1L);

        ordem.verify(contaService)
                .buscarContaAtivaComBloqueio(2L);

        ordem.verifyNoMoreInteractions();

        assertEquals(
                StatusTransacao.APROVADA,
                response.status());

        assertEquals(2L, response.contaOrigemId());
        assertEquals(1L, response.contaDestinoId());

        assertEquals(
                new BigDecimal("100.00"),
                contaDestino.getSaldo());

        assertEquals(
                new BigDecimal("1100.00"),
                contaOrigem.getSaldo());

        verify(transacaoRepository)
                .save(any(Transacao.class));
    }

    // TU17 - Dados insuficientes para análise de fraude.

    @Test
    void deveRegistrarTransferenciaPendenteComDadosInsuficientes() {

        contaOrigem.getCliente()
                .setDataNascimento(null);

        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.TRANSFERENCIA,
                        1L,
                        2L,
                        new BigDecimal("150.00"),
                        Modalidade.PIX,
                        CategoriaTransacao.FAMILIA
                );

        simularBuscaDasContas();
        simularPersistencia();

        TransacaoResponseDTO response =
                transacaoService.realizar(request);

        assertEquals(
                StatusTransacao.PENDENTE,
                response.status());

        assertNull(response.riscoFraude());
        assertNull(response.probabilidadeFraude());

        assertEquals(
                new BigDecimal("1000.00"),
                contaOrigem.getSaldo());

        assertEquals(
                new BigDecimal("200.00"),
                contaDestino.getSaldo());

        verifyNoInteractions(analiseFraudeClient);

        verify(transacaoRepository)
                .save(any(Transacao.class));
    }

    // TU18 - Validar os 11 atributos enviados
    // ao detector de fraudes.

    @Test
    void deveConstruirRequisicaoFraudeConformeContrato() {

        TransacaoRequestDTO request =
                new TransacaoRequestDTO(
                        TipoTransacao.TRANSFERENCIA,
                        1L,
                        2L,
                        new BigDecimal("150.00"),
                        Modalidade.PIX,
                        CategoriaTransacao.FAMILIA
                );

        simularBuscaDasContas();
        simularPersistencia();

        List<StatusTransacao> statusEfetivados =
                List.of(
                        StatusTransacao.APROVADA,
                        StatusTransacao.EM_ANALISE
                );

        // Simula um destino conhecido.

        when(transacaoRepository
                .existsByContaIdAndContaDestinoIdAndTipoAndStatusIn(
                        1L,
                        2L,
                        TipoTransacao.TRANSFERENCIA,
                        statusEfetivados))
                .thenReturn(true);

        // Simula duas movimentações nas últimas 24 horas.

        when(transacaoRepository
                .countByContaIdAndDataHoraGreaterThanEqualAndDataHoraLessThanAndStatusIn(
                        eq(1L),
                        any(LocalDateTime.class),
                        any(LocalDateTime.class),
                        eq(statusEfetivados)))
                .thenReturn(2L);

        when(analiseFraudeClient.analisarRisco(
                any(AnaliseFraudeRequest.class)))
                .thenReturn(Optional.of(
                        new AnaliseFraudeResponse(false, 0.002)));

        // Act

        TransacaoResponseDTO response =
                transacaoService.realizar(request);

        // Captura a requisição enviada ao detector.

        ArgumentCaptor<AnaliseFraudeRequest> captor =
                ArgumentCaptor.forClass(
                        AnaliseFraudeRequest.class);

        verify(analiseFraudeClient)
                .analisarRisco(captor.capture());

        AnaliseFraudeRequest requisicaoFraude =
                captor.getValue();

        // Assert - Validação dos 11 atributos.

        assertNotNull(requisicaoFraude.data_hora());

        assertEquals(
                response.dataHora(),
                LocalDateTime.parse(
                        requisicaoFraude.data_hora()));

        assertEquals(
                Integer.valueOf(39),
                requisicaoFraude.idade_cliente());

        assertEquals(
                "corrente",
                requisicaoFraude.tipo_conta());

        assertEquals(
                "transferencia",
                requisicaoFraude.tipo_transacao());

        assertEquals(
                "pix",
                requisicaoFraude.modalidade());

        assertEquals(
                "familia",
                requisicaoFraude.categoria());

        assertEquals(
                new BigDecimal("150.00"),
                requisicaoFraude.valor());

        assertEquals(
                new BigDecimal("1000.00"),
                requisicaoFraude.saldo_antes());

        assertEquals(
                "nao",
                requisicaoFraude.destino_novo());

        assertEquals(
                Long.valueOf(100L),
                requisicaoFraude.idade_conta_destino_dias());

        assertEquals(
                Long.valueOf(2L),
                requisicaoFraude.transacoes_24h());

        // Valida a janela temporal de 24 horas.

        LocalDateTime dataHora =
                LocalDateTime.parse(
                        requisicaoFraude.data_hora());

        verify(transacaoRepository)
                .countByContaIdAndDataHoraGreaterThanEqualAndDataHoraLessThanAndStatusIn(
                        1L,
                        dataHora.minusHours(24),
                        dataHora,
                        statusEfetivados);

        assertEquals(
                StatusTransacao.APROVADA,
                response.status());

        assertEquals(
                new BigDecimal("850.00"),
                contaOrigem.getSaldo());

        assertEquals(
                new BigDecimal("350.00"),
                contaDestino.getSaldo());

        verify(transacaoRepository)
                .save(any(Transacao.class));
    }
}