package com.bancoelas.ai.service;

import com.bancoelas.ai.dto.ChatRequestDTO;
import com.bancoelas.ai.dto.ChatResponseDTO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;

import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Testa o ChatService sem chamar a Groq: o ChatClient é simulado (mock).
@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private ChatClient chatClient;

    @Mock
    private ChatClient.ChatClientRequestSpec requestSpec;

    @Mock
    private ChatClient.CallResponseSpec callSpec;

    @Captor
    private ArgumentCaptor<Consumer<ChatClient.AdvisorSpec>> advisorCaptor;

    private ChatService chatService;

    @BeforeEach
    void setUp() {
        chatService = new ChatService(chatClient);
    }

    private void simularRespostaDaLlm(String mensagem, String resposta) {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(mensagem)).thenReturn(requestSpec);
        when(requestSpec.advisors(ArgumentMatchers.<Consumer<ChatClient.AdvisorSpec>>any()))
                .thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callSpec);
        when(callSpec.content()).thenReturn(resposta);
    }

    // Executa o lambda enviado ao ChatClient e devolve o conversationId que ele definiu na memória.
    private String conversationIdEnviadoAMemoria() {
        verify(requestSpec).advisors(advisorCaptor.capture());
        ChatClient.AdvisorSpec spec = org.mockito.Mockito.mock(ChatClient.AdvisorSpec.class);
        ArgumentCaptor<Object> valor = ArgumentCaptor.forClass(Object.class);
        when(spec.param(ArgumentMatchers.eq(ChatMemory.CONVERSATION_ID), valor.capture())).thenReturn(spec);
        advisorCaptor.getValue().accept(spec);
        return (String) valor.getValue();
    }

    @Test
    void chat_deveRetornarARespostaDaLlmEOConversationIdInformado() {
        simularRespostaDaLlm("Qual é o meu saldo?", "Seu saldo atual é R$ 350,00.");

        ChatResponseDTO resposta = chatService.chat(new ChatRequestDTO("teste-1", "Qual é o meu saldo?"));

        assertEquals("teste-1", resposta.conversationId());
        assertEquals("Seu saldo atual é R$ 350,00.", resposta.response());
    }

    @Test
    void chat_deveUsarOConversationIdComoChaveDaMemoria() {
        simularRespostaDaLlm("Olá", "Olá! Como posso ajudar?");

        chatService.chat(new ChatRequestDTO("conversa-abc", "Olá"));

        assertEquals("conversa-abc", conversationIdEnviadoAMemoria());
    }

    @Test
    void chat_semConversationId_deveGerarUmUuid() {
        simularRespostaDaLlm("Olá", "Olá!");

        ChatResponseDTO resposta = chatService.chat(new ChatRequestDTO(null, "Olá"));

        assertDoesNotThrow(() -> UUID.fromString(resposta.conversationId()));
        assertEquals(resposta.conversationId(), conversationIdEnviadoAMemoria());
    }

    @Test
    void chat_conversationIdEmBranco_deveGerarUmUuid() {
        simularRespostaDaLlm("Olá", "Olá!");

        ChatResponseDTO resposta = chatService.chat(new ChatRequestDTO("   ", "Olá"));

        assertNotEquals("   ", resposta.conversationId());
        assertDoesNotThrow(() -> UUID.fromString(resposta.conversationId()));
    }

    @Test
    void chat_conversasNovasSemIdDevemReceberIdsDiferentes() {
        simularRespostaDaLlm("Olá", "Olá!");

        String primeiro = chatService.chat(new ChatRequestDTO(null, "Olá")).conversationId();
        String segundo = chatService.chat(new ChatRequestDTO(null, "Olá")).conversationId();

        assertNotEquals(primeiro, segundo);
    }

    @Test
    void chat_deveEnviarAMensagemDaClienteALlm() {
        simularRespostaDaLlm("Tenho transações suspeitas?", "Há uma transação suspeita.");

        chatService.chat(new ChatRequestDTO("t", "Tenho transações suspeitas?"));

        verify(requestSpec).user("Tenho transações suspeitas?");
    }
}
