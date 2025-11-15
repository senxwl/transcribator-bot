package com.transcribator.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/**
 * Конфигурационные свойства для Whisper
 * 
 * Настройки для локального whisper.cpp:
 * - Путь к исполняемому файлу
 * - Путь к модели
 * - Временная директория
 * - Ограничения размера файлов
 */
@Data
@Component
@Validated
@ConfigurationProperties(prefix = "whisper")
public class WhisperProperties {
    
    /**
     * Путь к исполняемому файлу whisper.cpp
     * Обычно: /opt/homebrew/bin/whisper (после установки через brew)
     */
    @NotBlank(message = "Путь к Whisper не может быть пустым")
    private String executablePath = "/opt/homebrew/bin/whisper";
    
    /**
     * Путь к файлу модели Whisper
     * Модель будет скачана автоматически при первом запуске
     */
    @NotBlank(message = "Путь к модели Whisper не может быть пустым")
    private String modelPath = "./models/ggml-base.bin";
    
    /**
     * Временная директория для обработки файлов
     */
    @NotBlank(message = "Временная директория не может быть пустой")
    private String tempDir = "./temp";
    
    /**
     * Максимальный размер файла в мегабайтах
     */
    @Positive(message = "Максимальный размер файла должен быть положительным")
    private int maxFileSize = 50;
}
