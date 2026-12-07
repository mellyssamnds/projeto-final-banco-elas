package com.bancoelas.ai.service;


import com.bancoelas.ai.dto.ChatRequestDTO;
import com.bancoelas.ai.dto.ChatResponseDTO;

import java.util.UUID;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    private final ChatClient chatClient;

    public ChatService(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    public ChatResponseDTO chat(ChatRequestDTO request) {

        final String conversationId =
                request.conversationId() == null ||
                        request.conversationId().isBlank()
                        ? UUID.randomUUID().toString()
                        : request.conversationId();

        String response = chatClient.prompt()
                .user(request.message())
                .advisors(advisor -> advisor.param(
                        ChatMemory.CONVERSATION_ID,
                        conversationId
                ))
                .call()
                .content();

        return new ChatResponseDTO(
                conversationId,
                response
        );
    }
}