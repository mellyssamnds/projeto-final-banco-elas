package com.bancoelas.service;

import com.bancoelas.dto.ContaRequest;
import com.bancoelas.dto.ContaResponse;
import com.bancoelas.exception.NaoEncontradoException;
import com.bancoelas.exception.RegraNegocioException;
import com.bancoelas.model.Cliente;
import com.bancoelas.model.Conta;
import com.bancoelas.model.StatusConta;
import com.bancoelas.model.TipoConta;
import com.bancoelas.repository.ClienteRepository;
import com.bancoelas.repository.ContaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ContaServiceTest {

    // Cria versões simuladas dos repositories
    @Mock
    private ContaRepository contaRepository;

    @Mock
    private ClienteRepository clienteRepository;

    // Cria o Service real com os repositories simulados
    @InjectMocks
    private ContaService contaService;

    private Cliente cliente;
    private Conta conta;
    private ContaRequest request;

    // Prepara os dados antes de cada teste
    @BeforeEach
    void setUp() {

        cliente = new Cliente();
        cliente.setId(1L);
        cliente.setNome("Maria Silva");
        cliente.setCpf("12345678909");
        cliente.setEmail("maria@example.com");
        cliente.setDataNascimento(
                LocalDate.of(1995, 5, 10)
        );

        conta = new Conta();
        conta.setId(1L);
        conta.setCliente(cliente);
        conta.setNumeroConta("12345678");
        conta.setTipo(TipoConta.CORRENTE);
        conta.setSaldo(BigDecimal.ZERO);
        conta.setLimiteChequeEspecial(
                new BigDecimal("500.00")
        );
        conta.setStatus(StatusConta.ATIVA);
        conta.setDataAbertura(LocalDate.now());

        request = new ContaRequest(
                cliente.getId(),
                TipoConta.CORRENTE
        );
    }

    // Teste 1 - Criar conta corrente com sucesso
    @Test
    void deveCriarContaCorrenteComSucesso() {

        // Arrange - Preparação
        when(clienteRepository.findById(request.clienteId()))
                .thenReturn(Optional.of(cliente));

        when(contaRepository.existsByNumeroConta(anyString()))
                .thenReturn(false);

        when(contaRepository.save(any(Conta.class)))
                .thenAnswer(invocation -> {

                    Conta contaSalva = invocation.getArgument(0);
                    contaSalva.setId(1L);

                    return contaSalva;
                });

        // Act - Execução
        ContaResponse response = contaService.criar(request);

        // Assert - Validação
        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals(cliente.getId(), response.clienteId());

        // Valida o número da conta
        assertNotNull(response.numeroConta());
        // Verifica se toda a String atende ao padrão
        assertTrue(response.numeroConta().matches("[0-9]{8}"));

        // Valida as regras de negócio
        assertEquals(TipoConta.CORRENTE, response.tipo());
        assertEquals(BigDecimal.ZERO, response.saldo());

        assertEquals(
                new BigDecimal("500.00"),
                response.limiteChequeEspecial()
        );

        assertEquals(StatusConta.ATIVA, response.status());
        assertEquals(LocalDate.now(), response.dataAbertura());

        // Verifica as interações com os repositories
        verify(clienteRepository).findById(request.clienteId());

        verify(contaRepository)
                .existsByNumeroConta(response.numeroConta());

        verify(contaRepository).save(any(Conta.class));
    }

    // Teste 2 - Criar conta poupança com sucesso
    @Test
    void deveCriarContaPoupancaComSucesso() {

        // Arrange - Preparação
        ContaRequest request = new ContaRequest(
                1L,
                TipoConta.POUPANCA
        );

        when(clienteRepository.findById(1L))
                .thenReturn(Optional.of(cliente));

        when(contaRepository.existsByNumeroConta(anyString()))
                .thenReturn(false);

        when(contaRepository.save(any(Conta.class)))
                .thenAnswer(invocation -> {
                    Conta contaSalva = invocation.getArgument(0);
                    contaSalva.setId(1L);
                    return contaSalva;
                });

        // Act - Execução
        ContaResponse response = contaService.criar(request);

        // Assert - Validação
        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals(1L, response.clienteId());
        assertEquals(TipoConta.POUPANCA, response.tipo());
        assertEquals(StatusConta.ATIVA, response.status());
        assertEquals(BigDecimal.ZERO, response.saldo());
        assertEquals(BigDecimal.ZERO, response.limiteChequeEspecial());

        assertNotNull(response.numeroConta());
        assertTrue(response.numeroConta().matches("\\d{8}"));

        verify(clienteRepository).findById(1L);
        verify(contaRepository).existsByNumeroConta(anyString());
        verify(contaRepository).save(any(Conta.class));
    }

    // Teste 3 - Impedir abertura de conta para cliente inexistente
    @Test
    void deveImpedirAberturaDeContaParaClienteInexistente() {

        // Arrange - Preparação
        ContaRequest request = new ContaRequest(
                999L,
                TipoConta.CORRENTE
        );

        when(clienteRepository.findById(999L))
                .thenReturn(Optional.empty());

        // Act e Assert - Execução e validação
        NaoEncontradoException exception = assertThrows(
                NaoEncontradoException.class,
                () -> contaService.criar(request)
        );

        assertEquals(
                "Cliente não encontrado.",
                exception.getMessage()
        );

        verify(clienteRepository).findById(999L);

        verifyNoInteractions(contaRepository);
    }

    // Teste 4 - RN02: gerar outro número de conta em caso de duplicidade
    @Test
    void deveGerarOutroNumeroQuandoHouverDuplicidade() {

        // Arrange - Preparação
        ContaRequest request = new ContaRequest(
                1L,
                TipoConta.CORRENTE
        );

        when(clienteRepository.findById(1L))
                .thenReturn(Optional.of(cliente));

        // Primeira consulta: número já existe
        // Segunda consulta: número disponível
        when(contaRepository.existsByNumeroConta(anyString()))
                .thenReturn(true, false);

        when(contaRepository.save(any(Conta.class)))
                .thenAnswer(invocation -> {
                    Conta contaSalva = invocation.getArgument(0);
                    contaSalva.setId(1L);
                    return contaSalva;
                });

        // Act - Execução
        ContaResponse response = contaService.criar(request);

        // Assert - Validação
        assertNotNull(response);
        assertNotNull(response.numeroConta());
        assertTrue(response.numeroConta().matches("\\d{8}"));

        verify(clienteRepository).findById(1L);

        // Confirma que houve duas consultas de número - times verifica quantas vezes o método foi executado
        verify(contaRepository, times(2))
                .existsByNumeroConta(anyString());

        // Confirma que a conta foi salva apenas uma vez
        verify(contaRepository, times(1))
                .save(any(Conta.class));
    }

    // Teste 5 - Consultar uma conta existente
    @Test
    void deveBuscarContaPorIdComSucesso() {

        // Arrange - Preparação
        Conta conta = new Conta();

        conta.setId(1L);
        conta.setCliente(cliente);
        conta.setNumeroConta("12345678");
        conta.setTipo(TipoConta.CORRENTE);
        conta.setSaldo(new BigDecimal("250.00"));
        conta.setLimiteChequeEspecial(new BigDecimal("500.00"));
        conta.setStatus(StatusConta.ATIVA);
        conta.setDataAbertura(LocalDate.now());

        when(contaRepository.findById(1L))
                .thenReturn(Optional.of(conta));

        // Act - Execução
        ContaResponse response = contaService.buscarPorId(1L);

        // Assert - Validação
        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals(1L, response.clienteId());
        assertEquals("12345678", response.numeroConta());
        assertEquals(TipoConta.CORRENTE, response.tipo());
        assertEquals(new BigDecimal("250.00"), response.saldo());
        assertEquals(new BigDecimal("500.00"),
                response.limiteChequeEspecial());
        assertEquals(StatusConta.ATIVA, response.status());
        assertEquals(conta.getDataAbertura(), response.dataAbertura());

        verify(contaRepository).findById(1L);

        // Garante que a consulta não realiza salvamentos - never confirma que o método save não foi chamado
        verify(contaRepository, never()).save(any(Conta.class));
    }

    // Teste 6 - Consultar uma conta inexistente
    @Test
    void deveLancarExcecaoAoBuscarContaInexistente() {

        // Arrange - Preparação
        when(contaRepository.findById(999L))
                .thenReturn(Optional.empty());

        // Act e Assert - Execução e validação
        NaoEncontradoException exception = assertThrows(
                NaoEncontradoException.class,
                () -> contaService.buscarPorId(999L)
        );

        assertEquals(
                "Conta não encontrada.",
                exception.getMessage()
        );

        verify(contaRepository).findById(999L);

        // Confirma que nenhuma conta foi salva
        verify(contaRepository, never()).save(any(Conta.class));
    }

    // Teste 7 - Buscar uma conta ativa (integração com P3)
    @Test
    void deveBuscarContaAtivaComSucesso() {

        // Arrange - Preparação
        Conta conta = new Conta();

        conta.setId(1L);
        conta.setCliente(cliente);
        conta.setNumeroConta("12345678");
        conta.setTipo(TipoConta.CORRENTE);
        conta.setStatus(StatusConta.ATIVA);
        conta.setSaldo(new BigDecimal("250.00"));
        conta.setLimiteChequeEspecial(
                new BigDecimal("500.00")
        );

        when(contaRepository.findById(1L))
                .thenReturn(Optional.of(conta));

        // Act - Execução
        Conta resultado = contaService.buscarContaAtiva(1L);

        // Assert - Validação
        assertNotNull(resultado);
        //Se ambos apontam para a mesma instância do objeto em memória
        assertSame(conta, resultado);
        assertEquals(StatusConta.ATIVA, resultado.getStatus());
        assertEquals(new BigDecimal("250.00"), resultado.getSaldo());
        assertEquals(new BigDecimal("500.00"),
                resultado.getLimiteChequeEspecial());

        verify(contaRepository).findById(1L);

        verify(contaRepository, never()).save(any(Conta.class));
    }

    //Teste 8 — Impedir operações em uma conta bloqueada
    @Test
    void deveImpedirOperacoesEmContaBloqueada() {

        // Arrange - Preparação
        Conta conta = new Conta();

        conta.setId(1L);
        conta.setCliente(cliente);
        conta.setNumeroConta("12345678");
        conta.setTipo(TipoConta.CORRENTE);
        conta.setSaldo(new BigDecimal("250.00"));
        conta.setLimiteChequeEspecial(new BigDecimal("500.00"));
        conta.setStatus(StatusConta.BLOQUEADA);

        when(contaRepository.findById(1L))
                .thenReturn(Optional.of(conta));

        // Act e Assert - Execução e validação
        RegraNegocioException exception = assertThrows(
                RegraNegocioException.class,
                () -> contaService.buscarContaAtiva(1L)
        );

        assertEquals(
                "A conta está bloqueada.",
                exception.getMessage()
        );

        // Confirma que a conta foi consultada
        verify(contaRepository).findById(1L);

        // Confirma que nenhuma conta foi salva
        verify(contaRepository, never()).save(any(Conta.class));
    }

    // Teste 9 - Consultar saldo da conta
    @Test
    void deveConsultarSaldoComSucesso() {

        // Arrange - Preparação
        Conta conta = new Conta();

        conta.setId(1L);
        conta.setCliente(cliente);
        conta.setNumeroConta("12345678");
        conta.setTipo(TipoConta.CORRENTE);
        conta.setSaldo(new BigDecimal("250.00"));
        conta.setLimiteChequeEspecial(new BigDecimal("500.00"));
        conta.setStatus(StatusConta.ATIVA);

        when(contaRepository.findById(1L))
                .thenReturn(Optional.of(conta));

        // Act - Execução
        BigDecimal saldo = contaService.consultarSaldo(1L);

        // Assert - Validação
        assertNotNull(saldo);
        assertEquals(new BigDecimal("250.00"), saldo);

        verify(contaRepository).findById(1L);

        // Confirma que a consulta não realiza salvamentos
        verify(contaRepository, never()).save(any(Conta.class));
    }

    // Teste 10 - Consultar saldo de conta inexistente
    @Test
    void deveLancarExcecaoAoConsultarSaldoDeContaInexistente() {

        // Arrange - Preparação
        when(contaRepository.findById(999L))
                .thenReturn(Optional.empty());

        // Act e Assert - Execução e validação
        NaoEncontradoException exception = assertThrows(
                NaoEncontradoException.class,
                () -> contaService.consultarSaldo(999L)
        );

        assertEquals(
                "Conta não encontrada.",
                exception.getMessage()
        );

        verify(contaRepository).findById(999L);

        // Confirma que nenhuma conta foi salva
        verify(contaRepository, never()).save(any(Conta.class));
    }

    // Teste 11 - Buscar conta ativa com bloqueio pessimista
    @Test
    void deveBuscarContaAtivaComBloqueioComSucesso() {

        // Arrange - Preparação
        Conta conta = new Conta();

        conta.setId(1L);
        conta.setCliente(cliente);
        conta.setNumeroConta("12345678");
        conta.setTipo(TipoConta.CORRENTE);
        conta.setSaldo(new BigDecimal("250.00"));
        conta.setLimiteChequeEspecial(new BigDecimal("500.00"));
        conta.setStatus(StatusConta.ATIVA);

        when(contaRepository.buscarPorIdComBloqueio(1L))
                .thenReturn(Optional.of(conta));

        // Act - Execução
        Conta resultado =
                contaService.buscarContaAtivaComBloqueio(1L);

        // Assert - Validação
        assertNotNull(resultado);
        assertSame(conta, resultado);
        assertEquals(StatusConta.ATIVA, resultado.getStatus());
        assertEquals(new BigDecimal("250.00"), resultado.getSaldo());
        assertEquals(new BigDecimal("500.00"),
                resultado.getLimiteChequeEspecial());

        // Confirma que a consulta com bloqueio foi utilizada
        verify(contaRepository).buscarPorIdComBloqueio(1L);

        // Garante que a consulta comum não foi utilizada
        verify(contaRepository, never()).findById(anyLong());

        // Confirma que nenhuma conta foi salva
        verify(contaRepository, never()).save(any(Conta.class));
    }

    // Teste 12 - Impedir operações em conta bloqueada
    // utilizando bloqueio pessimista
    @Test
    void deveImpedirOperacoesEmContaBloqueadaComBloqueio() {

        // Arrange - Preparação
        Conta conta = new Conta();

        conta.setId(1L);
        conta.setCliente(cliente);
        conta.setNumeroConta("12345678");
        conta.setTipo(TipoConta.CORRENTE);
        conta.setSaldo(new BigDecimal("250.00"));
        conta.setLimiteChequeEspecial(new BigDecimal("500.00"));
        conta.setStatus(StatusConta.BLOQUEADA);

        when(contaRepository.buscarPorIdComBloqueio(1L))
                .thenReturn(Optional.of(conta));

        // Act e Assert - Execução e validação
        RegraNegocioException exception = assertThrows(
                RegraNegocioException.class,
                () -> contaService.buscarContaAtivaComBloqueio(1L)
        );

        assertEquals(
                "A conta está bloqueada.",
                exception.getMessage()
        );

        // Confirma que a consulta com bloqueio foi utilizada
        verify(contaRepository).buscarPorIdComBloqueio(1L);

        // Garante que a consulta comum não foi utilizada
        verify(contaRepository, never()).findById(anyLong());

        // Confirma que nenhuma conta foi salva
        verify(contaRepository, never()).save(any(Conta.class));
    }

    // Teste 13 - Buscar conta inexistente com bloqueio pessimista
    @Test
    void deveLancarExcecaoAoBuscarContaInexistenteComBloqueio() {

        // Arrange - Preparação
        when(contaRepository.buscarPorIdComBloqueio(999L))
                .thenReturn(Optional.empty());

        // Act e Assert - Execução e validação
        NaoEncontradoException exception = assertThrows(
                NaoEncontradoException.class,
                () -> contaService.buscarContaAtivaComBloqueio(999L)
        );

        assertEquals(
                "Conta não encontrada.",
                exception.getMessage()
        );

        // Confirma que a consulta com bloqueio foi utilizada
        verify(contaRepository).buscarPorIdComBloqueio(999L);

        // Garante que a consulta comum não foi utilizada
        verify(contaRepository, never()).findById(anyLong());

        // Confirma que nenhuma conta foi salva
        verify(contaRepository, never()).save(any(Conta.class));
    }

    @Test
    void buscarPorNumeroConta_existente_deveRetornarConta() {

        // Arrange - Preparação do cenário
        when(contaRepository.findByNumeroConta("12345678"))
                .thenReturn(Optional.of(conta));

        // Act - Execução do método
        ContaResponse response =
                contaService.buscarPorNumeroConta("12345678");

        // Assert - Validação do resultado
        assertEquals(1L, response.id());
        assertEquals("12345678", response.numeroConta());
        assertEquals(TipoConta.CORRENTE, response.tipo());

        verify(contaRepository).findByNumeroConta("12345678");
    }

    @Test
    void buscarPorNumeroConta_inexistente_deveLancarNaoEncontrado() {

        when(contaRepository.findByNumeroConta("00000000"))
                .thenReturn(Optional.empty());

        NaoEncontradoException exception = assertThrows(
                NaoEncontradoException.class,
                () -> contaService.buscarPorNumeroConta("00000000")
        );

        assertEquals(
                "Conta não encontrada.",
                exception.getMessage()
        );

        verify(contaRepository).findByNumeroConta("00000000");
    }

}
