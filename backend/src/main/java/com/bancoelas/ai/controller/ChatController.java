package com.bancoelas.ai.controller;

import com.bancoelas.ai.dto.ChatRequestDTO;
import com.bancoelas.ai.dto.ChatResponseDTO;
import com.bancoelas.ai.service.ChatService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Assistente virtual", description = "Conversa com a Elisa, assistente de consultas que não movimenta dinheiro")
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ResponseEntity<ChatResponseDTO> chat(
            @Valid @RequestBody ChatRequestDTO request) {

        ChatResponseDTO response = chatService.chat(request);

        return ResponseEntity.ok(response);
    }
}