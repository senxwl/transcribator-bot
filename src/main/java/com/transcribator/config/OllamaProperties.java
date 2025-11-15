package com.transcribator.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/**
 * Конфигурационные свойства для Ollama
 * 
 * Настройки для локального Ollama сервера:
 * - URL сервера
 * - Модель для обработки текста
 * - Таймауты запросов
 */
@Data
@Component
@Validated
@ConfigurationProperties(prefix = "ollama")
public class OllamaProperties {
    
    /**
     * Базовый URL локального Ollama сервера
     * По умолчанию: http://localhost:11434
     */
    @NotBlank(message = "URL Ollama не может быть пустым")
    private String baseUrl = "http://localhost:11434";
    
    /**
     * Название модели для форматирования текста
     * Рекомендуется: llama3.1:8b-instruct для M1 Pro
     */
    @NotBlank(message = "Модель Ollama не может быть пустой")
    private String model = "llama3.1:8b-instruct";
    
    /**
     * Таймаут запросов к Ollama в секундах
     */
    @Positive(message = "Таймаут должен быть положительным")
    private int timeout = 30;
}
