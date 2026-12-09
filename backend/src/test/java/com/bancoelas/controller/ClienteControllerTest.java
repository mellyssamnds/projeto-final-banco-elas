package com.bancoelas.controller;

import com.bancoelas.dto.ClienteRequest;
import com.bancoelas.dto.ClienteResponse;
import com.bancoelas.exception.NaoEncontradoException;
import com.bancoelas.exception.RegraNegocioException;
import com.bancoelas.exception.TratadorDeErros;
import com.bancoelas.service.ClienteService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Testa a camada HTTP (rotas, validação e códigos de status) sem subir o Spring completo.
@ExtendWith(MockitoExtension.class)
class ClienteControllerTest {

    private static final String JSON_VALIDO = """
            {
              "nome": "Maria Silva",
              "cpf": "52998224725",
              "email": "maria.silva@example.com",
              "dataNascimento": "1990-05-10",
              "senha": "senha123"
            }
            """;

    @Mock
    private ClienteService clienteService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ClienteController(clienteService))
                .setControllerAdvice(new TratadorDeErros())
                .build();
    }

    private ClienteResponse clienteResposta() {
        return new ClienteResponse(1L, "Maria Silva", "52998224725",
                "maria.silva@example.com", LocalDate.of(1990, 5, 10));
    }

    // ---------- POST /clientes ----------

    @Test
    void criar_dadosValidos_deveRetornar201ComLocation() throws Exception {
        when(clienteService.criar(any(ClienteRequest.class))).thenReturn(clienteResposta());

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/clientes/1")))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nome").value("Maria Silva"))
                .andExpect(jsonPath("$.cpf").value("52998224725"));
    }

    @Test
    void criar_deveRepassarOsDadosDaRequisicaoAoService() throws Exception {
        when(clienteService.criar(any(ClienteRequest.class))).thenReturn(clienteResposta());

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_VALIDO))
                .andExpect(status().isCreated());

        ArgumentCaptor<ClienteRequest> captor = ArgumentCaptor.forClass(ClienteRequest.class);
        verify(clienteService).criar(captor.capture());
        assertEquals("Maria Silva", captor.getValue().nome());
        assertEquals("52998224725", captor.getValue().cpf());
        assertEquals(LocalDate.of(1990, 5, 10), captor.getValue().dataNascimento());
    }

    @Test
    void criar_corpoVazio_deveRetornar400ComDetalhesDosCampos() throws Exception {
        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.mensagem").value("Dados inválidos."))
                .andExpect(jsonPath("$.detalhes", hasItem("nome: Nome é obrigatório.")))
                .andExpect(jsonPath("$.detalhes", hasItem("cpf: CPF é obrigatório.")))
                .andExpect(jsonPath("$.detalhes", hasItem("email: E-mail é obrigatório.")))
                .andExpect(jsonPath("$.detalhes", hasItem("dataNascimento: Data de nascimento é obrigatória.")));

        verifyNoInteractions(clienteService);
    }

    @Test
    void criar_cpfComMenosDe11Digitos_deveRetornar400() throws Exception {
        String json = JSON_VALIDO.replace("52998224725", "123");

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes", hasItem("cpf: CPF deve ter 11 dígitos, só números.")));

        verify(clienteService, never()).criar(any());
    }

    @Test
    void criar_cpfComLetrasOuMascara_deveRetornar400() throws Exception {
        String json = JSON_VALIDO.replace("52998224725", "529.982.247-25");

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(clienteService);
    }

    @Test
    void criar_emailInvalido_deveRetornar400() throws Exception {
        String json = JSON_VALIDO.replace("maria.silva@example.com", "email-invalido");

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes", hasItem("email: E-mail inválido.")));

        verifyNoInteractions(clienteService);
    }

    @Test
    void criar_dataDeNascimentoNoFuturo_deveRetornar400() throws Exception {
        String json = JSON_VALIDO.replace("1990-05-10", LocalDate.now().plusDays(1).toString());

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes", hasItem("dataNascimento: Data de nascimento deve ficar no passado.")));

        verifyNoInteractions(clienteService);
    }

    @Test
    void criar_jsonMalFormatado_deveRetornar400() throws Exception {
        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ nome: sem aspas"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Corpo da requisição inválido ou mal formatado."));

        verifyNoInteractions(clienteService);
    }

    @Test
    void criar_cpfJaCadastrado_deveRetornar409() throws Exception {
        when(clienteService.criar(any(ClienteRequest.class)))
                .thenThrow(new RegraNegocioException("Já existe um cliente cadastrado com este CPF."));

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_VALIDO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.mensagem").value("Já existe um cliente cadastrado com este CPF."));
    }

    // ---------- GET /clientes ----------

    @Test
    void listar_deveRetornar200ComAListaDeClientes() throws Exception {
        when(clienteService.listar()).thenReturn(List.of(clienteResposta()));

        mockMvc.perform(get("/clientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nome").value("Maria Silva"));
    }

    @Test
    void listar_semClientes_deveRetornar200ComListaVazia() throws Exception {
        when(clienteService.listar()).thenReturn(List.of());

        mockMvc.perform(get("/clientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ---------- GET /clientes/{id} ----------

    @Test
    void buscarPorId_existente_deveRetornar200() throws Exception {
        when(clienteService.buscarPorId(1L)).thenReturn(clienteResposta());

        mockMvc.perform(get("/clientes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("maria.silva@example.com"));
    }

    @Test
    void buscarPorId_inexistente_deveRetornar404() throws Exception {
        when(clienteService.buscarPorId(99L))
                .thenThrow(new NaoEncontradoException("Cliente não encontrado. ID: 99"));

        mockMvc.perform(get("/clientes/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Cliente não encontrado. ID: 99"));
    }

    @Test
    void buscarPorId_idNaoNumerico_deveRetornar400() throws Exception {
        mockMvc.perform(get("/clientes/abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(clienteService);
    }
}
