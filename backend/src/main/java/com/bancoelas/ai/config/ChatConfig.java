package com.bancoelas.ai.config;

import com.bancoelas.ai.prompt.ElasSystemPrompt;
import com.bancoelas.ai.tools.FinancialTools;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatConfig {

    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .maxMessages(20)
                .build();
    }

    @Bean
    public ChatClient chatClient(
            ChatClient.Builder builder,
            ChatMemory chatMemory,
            ObjectProvider<FinancialTools> financialToolsProvider
    ) {

        builder
                .defaultSystem(ElasSystemPrompt.PROMPT)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor
                                .builder(chatMemory)
                                .build()
                );

        FinancialTools financialTools =
                financialToolsProvider.getIfAvailable();

        if (financialTools != null) {
            builder.defaultTools(financialTools);
        }

        return builder.build();
    }
}