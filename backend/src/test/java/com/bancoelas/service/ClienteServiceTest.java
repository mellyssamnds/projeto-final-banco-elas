package com.bancoelas.service;

import com.bancoelas.dto.ClienteRequest;
import com.bancoelas.dto.ClienteResponse;
import com.bancoelas.exception.NaoEncontradoException;
import com.bancoelas.exception.RegraNegocioException;
import com.bancoelas.model.Cliente;
import com.bancoelas.repository.ClienteRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

//Integra Mockito ao JUnit
@ExtendWith(MockitoExtension.class)
public class ClienteServiceTest {

        //Cria uma versão simulada do Repository
        @Mock
        private ClienteRepository clienteRepository;

        //Cria o Service real utilizando o Repository simulado
        @InjectMocks
        private ClienteService clienteService;

        private Cliente cliente;
        private ClienteRequest request;

        //Executa a preparação dos dados antes de cada teste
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

            request = new ClienteRequest(
                    cliente.getNome(),
                    cliente.getCpf(),
                    cliente.getEmail(),
                    cliente.getDataNascimento()
            );
        }

    //Teste 1 - cadastrar cliente com sucesso
    @Test
    void deveCriarClienteComSucesso() {

        // Arrange - Preparação
        when(clienteRepository.existsByCpf(request.cpf()))
                .thenReturn(false);

        when(clienteRepository.save(any(Cliente.class)))
                .thenReturn(cliente);

        // Act - Execução
        ClienteResponse response = clienteService.criar(request);

        // Assert - Validação
        assertNotNull(response);
        assertEquals(cliente.getId(), response.id());
        assertEquals(cliente.getNome(), response.nome());
        assertEquals(cliente.getCpf(), response.cpf());
        assertEquals(cliente.getEmail(), response.email());
        assertEquals(cliente.getDataNascimento(),
                response.dataNascimento());

        verify(clienteRepository).existsByCpf(request.cpf());
        verify(clienteRepository).save(any(Cliente.class));
    }

    //Teste 2 - RN01: CPF duplicado
    @Test
    void deveImpedirCadastroComCpfDuplicado() {

        // Arrange - Preparação
        when(clienteRepository.existsByCpf(request.cpf()))
                .thenReturn(true);

        // Act e Assert - Execução e validação
        RegraNegocioException exception = assertThrows(
                RegraNegocioException.class,
                () -> clienteService.criar(request)
        );

        assertEquals(
                "Já existe um cliente cadastrado com este CPF.",
                exception.getMessage()
        );

        verify(clienteRepository).existsByCpf(request.cpf());

        verify(clienteRepository, never())
                .save(any(Cliente.class));
    }


    //Teste 3 - Buscar cliente existente pelo ID
    @Test
    void deveBuscarClientePorIdComSucesso() {

        // Arrange - Preparação
        when(clienteRepository.findById(1L))
                .thenReturn(Optional.of(cliente));

        // Act - Execução
        ClienteResponse response = clienteService.buscarPorId(1L);

        // Assert - Validação
        assertNotNull(response);
        assertEquals(cliente.getId(), response.id());
        assertEquals(cliente.getNome(), response.nome());
        assertEquals(cliente.getCpf(), response.cpf());
        assertEquals(cliente.getEmail(), response.email());
        assertEquals(cliente.getDataNascimento(),
                response.dataNascimento());

        verify(clienteRepository).findById(1L);
    }

    //Teste 4 - Buscar cliente inexistente

    @Test
    void deveLancarExcecaoAoBuscarClienteInexistente() {

        // Arrange - Preparação
        when(clienteRepository.findById(999L))
                .thenReturn(Optional.empty());

        // Act e Assert - Execução e validação
        NaoEncontradoException exception = assertThrows(
                NaoEncontradoException.class,
                () -> clienteService.buscarPorId(999L)
        );

        assertEquals(
                "Cliente não encontrado.",
                exception.getMessage()
        );

        verify(clienteRepository).findById(999L);
    }

    //Teste 5 -Listar clientes cadastrados
    @Test
    void deveListarClientesComSucesso() {

        // Arrange - Preparação
        when(clienteRepository.findAll())
                .thenReturn(List.of(cliente));

        // Act - Execução
        List<ClienteResponse> response = clienteService.listar();

        // Assert - Validação
        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals(cliente.getId(), response.get(0).id());
        assertEquals(cliente.getNome(), response.get(0).nome());
        assertEquals(cliente.getCpf(), response.get(0).cpf());
        assertEquals(cliente.getEmail(), response.get(0).email());
        assertEquals(cliente.getDataNascimento(),
                response.get(0).dataNascimento());

        verify(clienteRepository).findAll();
    }

    //Teste 6 - Listar clientes quando não existem registros
    @Test
    void deveRetornarListaVaziaQuandoNaoExistiremClientes() {

        // Arrange - Preparação
        when(clienteRepository.findAll())
                .thenReturn(List.of());

        // Act - Execução
        List<ClienteResponse> response = clienteService.listar();

        // Assert - Validação
        assertNotNull(response);
        assertTrue(response.isEmpty());

        verify(clienteRepository).findAll();
    }
}

