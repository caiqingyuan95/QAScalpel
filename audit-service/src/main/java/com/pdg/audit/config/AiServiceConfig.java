package com.pdg.audit.config;

import com.pdg.audit.service.AuditAgent;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.service.AiServices;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class AiServiceConfig {

    @Value("${langchain4j.ollama.base-url}")
    private String ollamaBaseUrl;

    @Value("${langchain4j.ollama.model-name}")
    private String modelName;

    @Value("${langchain4j.ollama.timeout}")
    private Duration timeout;

    @Value("${langchain4j.ollama.temperature}")
    private double temperature;

    @Bean
    public ChatLanguageModel chatLanguageModel() {
        return OllamaChatModel.builder()
                .baseUrl(ollamaBaseUrl)
                .modelName(modelName)
                .timeout(timeout)
                .temperature(temperature)
                .build();
    }

    @Bean
    public AuditAgent auditAgent(ChatLanguageModel chatLanguageModel) {
        return AiServices.builder(AuditAgent.class)
                .chatLanguageModel(chatLanguageModel)
                .build();
    }
}
