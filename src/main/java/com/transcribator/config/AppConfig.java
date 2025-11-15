package com.transcribator.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

/**
 * Основная конфигурация приложения
 * 
 * Создаёт необходимые бины для:
 * - HTTP клиента (WebClient) для Ollama
 * - JSON парсера (ObjectMapper)
 * - Telegram Bots API
 */
@Slf4j
@Configuration
public class AppConfig {
    
    /**
     * WebClient для HTTP запросов к Ollama
     * 
     * Почему WebClient:
     * - Современный реактивный HTTP клиент
     * - Лучшая производительность чем RestTemplate
     * - Поддержка таймаутов и настройки соединений
     */
    @Bean
    public WebClient webClient(OllamaProperties ollamaProperties) {
        return WebClient.builder()
            .baseUrl(ollamaProperties.getBaseUrl())
            .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024)) // 10MB буфер
            .build();
    }
    
    /**
     * ObjectMapper для работы с JSON
     * 
     * Используется для:
     * - Парсинга ответов от Ollama API
     * - Сериализации запросов
     */
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
    
    /**
     * TelegramBotsApi для регистрации ботов
     * 
     * Создаёт API с DefaultBotSession для long polling
     */
    @Bean
    public TelegramBotsApi telegramBotsApi() throws TelegramApiException {
        return new TelegramBotsApi(DefaultBotSession.class);
    }
}
