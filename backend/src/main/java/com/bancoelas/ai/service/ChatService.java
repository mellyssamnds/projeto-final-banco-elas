package com.bancoelas.ai.service;

import com.bancoelas.ai.dto.ChatRequestDTO;
import com.bancoelas.ai.dto.ChatResponseDTO;
import com.bancoelas.ai.tools.FinancialTools;

import com.bancoelas.service.ContaService;
import com.bancoelas.service.ConsultaTransacaoService;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ChatService {

    private final ChatClient chatClient;
    private final ContaService contaService;
    private final ConsultaTransacaoService consultaTransacaoService;

    public ChatService(
            ChatClient chatClient,
            ContaService contaService,
            ConsultaTransacaoService consultaTransacaoService
    ) {
        this.chatClient = chatClient;
        this.contaService = contaService;
        this.consultaTransacaoService = consultaTransacaoService;
    }

    public ChatResponseDTO chat(ChatRequestDTO request) {

        Long contaId = request.contaId();

        // Valida se a conta existe antes de consultar a LLM.
        contaService.buscarPorId(contaId);

        String conversationId = request.conversationId();

        if (conversationId == null || conversationId.isBlank()) {
            conversationId = UUID.randomUUID().toString();
        }

        // Separa a memória por conta e conversa.
        String memoryId = "conta:" + contaId
                + ":conversa:" + conversationId;

        // Cria ferramentas vinculadas à conta da requisição.
        FinancialTools financialTools = new FinancialTools(
                contaService,
                consultaTransacaoService,
                contaId
        );

        String response = chatClient.prompt()
                .user(request.message())
                .tools(financialTools)
                .advisors(advisor ->
                        advisor.param(
                                ChatMemory.CONVERSATION_ID,
                                memoryId
                        )
                )
                .call()
                .content();

        return new ChatResponseDTO(
                conversationId,
                response
        );
    }
}