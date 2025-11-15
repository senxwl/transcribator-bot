package com.transcribator;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Главный класс приложения Telegram-бота для транскрибации
 * 
 * Этот бот работает полностью локально:
 * - Использует whisper.cpp для распознавания речи
 * - Использует Ollama для форматирования текста
 * - Не требует внешних API (кроме Telegram Bot API)
 */
@Slf4j
@SpringBootApplication
public class TranscribatorBotApplication {

    public static void main(String[] args) {
        log.info("🚀 Запуск Telegram Transcribator Bot...");
        
        try {
            // Запуск Spring Boot приложения
            // TelegramBotsApi будет создан в AppConfig как Spring Bean
            SpringApplication.run(TranscribatorBotApplication.class, args);
            
            log.info("🎉 Telegram Transcribator Bot успешно запущен!");
            
        } catch (Exception e) {
            log.error("❌ Критическая ошибка при запуске приложения: {}", e.getMessage(), e);
            System.exit(1);
        }
    }
}
