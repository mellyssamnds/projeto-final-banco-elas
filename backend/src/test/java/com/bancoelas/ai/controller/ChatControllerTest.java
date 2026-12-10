package com.bancoelas.ai.controller;

import com.bancoelas.ai.dto.ChatRequestDTO;
import com.bancoelas.ai.dto.ChatResponseDTO;
import com.bancoelas.ai.service.ChatService;
import com.bancoelas.exception.TratadorDeErros;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ChatControllerTest {

    @Mock
    private ChatService chatService;

    private MockMvc mockMvc;

    private static final Long CONTA_TESTE = 7L;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ChatController(chatService))
                .setControllerAdvice(new TratadorDeErros())
                .build();
    }

    @Test
    void chat_mensagemValida_deveRetornar200ComConversationIdEResposta() throws Exception {
        when(chatService.chat(any(ChatRequestDTO.class)))
                .thenReturn(new ChatResponseDTO("teste-1", "Seu saldo atual é R$ 350,00."));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contaId\": 7, \"conversationId\": \"teste-1\", \"message\": \"Qual é o meu saldo?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId").value("teste-1"))
                .andExpect(jsonPath("$.response").value("Seu saldo atual é R$ 350,00."));
    }

    @Test
    void chat_deveRepassarMensagemEConversationIdAoService() throws Exception {
        when(chatService.chat(any(ChatRequestDTO.class)))
                .thenReturn(new ChatResponseDTO("teste-1", "ok"));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contaId\": 7, \"conversationId\": \"teste-1\", \"message\": \"Olá\"}"))
                .andExpect(status().isOk());

        ArgumentCaptor<ChatRequestDTO> captor = ArgumentCaptor.forClass(ChatRequestDTO.class);
        verify(chatService).chat(captor.capture());
        assertEquals("teste-1", captor.getValue().conversationId());
        assertEquals("Olá", captor.getValue().message());
        assertEquals(CONTA_TESTE, captor.getValue().contaId());
    }

    @Test
    void chat_semConversationId_deveSerAceito() throws Exception {
        when(chatService.chat(any(ChatRequestDTO.class)))
                .thenReturn(new ChatResponseDTO("id-gerado", "Olá!"));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contaId\": 7, \"message\": \"Olá\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId").value("id-gerado"));

        ArgumentCaptor<ChatRequestDTO> captor = ArgumentCaptor.forClass(ChatRequestDTO.class);
        verify(chatService).chat(captor.capture());
        assertNull(captor.getValue().conversationId());
    }

    @Test
    void chat_semMensagem_deveRetornar400() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contaId\": 7, \"conversationId\": \"teste-1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Dados inválidos."));

        verifyNoInteractions(chatService);
    }

    @Test
    void chat_mensagemEmBranco_deveRetornar400() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contaId\": 7, \"message\": \"   \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatService);
    }

    @Test
    void chat_mensagemComMaisDe2000Caracteres_deveRetornar400() throws Exception {
        String longa = "a".repeat(2001);

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contaId\": 7, \"message\": \"" + longa + "\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatService);
    }

    @Test
    void chat_mensagemComExatamente2000Caracteres_deveSerAceita() throws Exception {
        when(chatService.chat(any(ChatRequestDTO.class)))
                .thenReturn(new ChatResponseDTO("x", "ok"));
        String limite = "a".repeat(2000);

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contaId\": 7, \"message\": \"" + limite + "\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void chat_conversationIdComMaisDe100Caracteres_deveRetornar400() throws Exception {
        String idLongo = "c".repeat(101);

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contaId\": 7, \"conversationId\": \"" + idLongo + "\", \"message\": \"Olá\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatService);
    }

    @Test
    void chat_jsonMalFormatado_deveRetornar400() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ message: Olá"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatService);
    }

    @Test
    void chat_metodoGet_naoDeveSerPermitido() throws Exception {
        mockMvc.perform(get("/api/chat"))
                .andExpect(status().isMethodNotAllowed());

        verifyNoInteractions(chatService);
    }
    @Test
    void chat_semContaId_deveRetornar400() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"Olá\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(chatService);
    }
    @Test
    void chat_contaIdZero_deveRetornar400() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contaId\": 0, \"message\": \"Olá\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(chatService);
    }
    @Test
    void chat_contaIdNegativo_deveRetornar400() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contaId\": -1, \"message\": \"Olá\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(chatService);
    }
}