package com.bancoelas.ai.service;

import com.bancoelas.ai.dto.ChatRequestDTO;
import com.bancoelas.ai.dto.ChatResponseDTO;
import com.bancoelas.service.ContaService;
import com.bancoelas.service.ConsultaTransacaoService;
import com.bancoelas.ai.tools.FinancialTools;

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

    @Mock
    private ContaService contaService;

    @Mock
    private ConsultaTransacaoService consultaTransacaoService;

    @Captor
    private ArgumentCaptor<Consumer<ChatClient.AdvisorSpec>> advisorCaptor;

    private ChatService chatService;
    private static final Long CONTA_TESTE = 7L;

    @BeforeEach
    void setUp() {
        chatService = new ChatService(
                chatClient,
                contaService,
                consultaTransacaoService
        );
    }

    private void simularRespostaDaLlm(String mensagem, String resposta) {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(mensagem)).thenReturn(requestSpec);
        when(requestSpec.tools(ArgumentMatchers.any(FinancialTools.class))).thenReturn(requestSpec);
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

        ChatResponseDTO resposta = chatService.chat(new ChatRequestDTO("teste-1", CONTA_TESTE, "Qual é o meu saldo?"));

        assertEquals("teste-1", resposta.conversationId());
        assertEquals("Seu saldo atual é R$ 350,00.", resposta.response());
    }

    @Test
    void chat_deveUsarContaEConversationIdComoChaveDaMemoria() {
        simularRespostaDaLlm("Olá", "Olá! Como posso ajudar?");

        chatService.chat(new ChatRequestDTO("conversa-abc", CONTA_TESTE, "Olá"));

        assertEquals("conta:7:conversa:conversa-abc", conversationIdEnviadoAMemoria());
    }

    @Test
    void chat_semConversationId_deveGerarUmUuid() {
        simularRespostaDaLlm("Olá", "Olá!");

        ChatResponseDTO resposta = chatService.chat(new ChatRequestDTO(null, CONTA_TESTE, "Olá"));

        assertDoesNotThrow(() -> UUID.fromString(resposta.conversationId()));
        assertEquals("conta:7:conversa:" + resposta.conversationId(), conversationIdEnviadoAMemoria());
    }

    @Test
    void chat_conversationIdEmBranco_deveGerarUmUuid() {
        simularRespostaDaLlm("Olá", "Olá!");

        ChatResponseDTO resposta = chatService.chat(new ChatRequestDTO("   ", CONTA_TESTE, "Olá"));

        assertNotEquals("   ", resposta.conversationId());
        assertDoesNotThrow(() -> UUID.fromString(resposta.conversationId()));
    }

    @Test
    void chat_conversasNovasSemIdDevemReceberIdsDiferentes() {
        simularRespostaDaLlm("Olá", "Olá!");

        String primeiro = chatService.chat(new ChatRequestDTO(null, CONTA_TESTE, "Olá")).conversationId();
        String segundo = chatService.chat(new ChatRequestDTO(null, CONTA_TESTE, "Olá")).conversationId();

        assertNotEquals(primeiro, segundo);
    }

    @Test
    void chat_deveEnviarAMensagemDaClienteALlm() {
        simularRespostaDaLlm("Tenho transações suspeitas?", "Há uma transação suspeita.");

        chatService.chat(new ChatRequestDTO("t", CONTA_TESTE, "Tenho transações suspeitas?"));

        verify(requestSpec).user("Tenho transações suspeitas?");
    }
    @Test
    void chat_mesmaConversaEmContasDiferentes_deveSepararMemoria() {
        simularRespostaDaLlm("Olá", "Olá!");
        chatService.chat(new ChatRequestDTO("mesma", 1L, "Olá"));
        chatService.chat(new ChatRequestDTO("mesma", 2L, "Olá"));
        verify(requestSpec, org.mockito.Mockito.times(2)).advisors(advisorCaptor.capture());
        java.util.List<String> chaves = new java.util.ArrayList<>();
        for (Consumer<ChatClient.AdvisorSpec> advisor : advisorCaptor.getAllValues()) {
            ChatClient.AdvisorSpec spec = org.mockito.Mockito.mock(ChatClient.AdvisorSpec.class);
            ArgumentCaptor<Object> valor = ArgumentCaptor.forClass(Object.class);
            when(spec.param(ArgumentMatchers.eq(ChatMemory.CONVERSATION_ID), valor.capture())).thenReturn(spec);
            advisor.accept(spec);
            chaves.add((String) valor.getValue());
        }
        assertEquals(java.util.List.of("conta:1:conversa:mesma", "conta:2:conversa:mesma"), chaves);
        verify(contaService).buscarPorId(1L);
        verify(contaService).buscarPorId(2L);
    }
}