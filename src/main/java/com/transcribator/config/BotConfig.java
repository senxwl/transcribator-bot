package com.transcribator.config;

import com.transcribator.bot.TranscribatorTelegramBot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import jakarta.annotation.PostConstruct;

/**
 * Конфигурация для регистрации Telegram бота
 * 
 * Этот класс отвечает за:
 * - Регистрацию бота в Telegram Bots API
 * - Инициализацию после создания всех Spring бинов
 * - Обработку ошибок регистрации
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class BotConfig {
    
    private final TelegramBotsApi telegramBotsApi;
    private final TranscribatorTelegramBot transcribatorBot;
    
    /**
     * Регистрирует бота после инициализации всех Spring компонентов
     * 
     * Почему @PostConstruct:
     * - Гарантирует, что все зависимости уже созданы
     * - Выполняется после конструктора и внедрения зависимостей
     * - Позволяет корректно обработать ошибки регистрации
     */
    @PostConstruct
    public void registerBot() {
        try {
            // Сначала пробуем очистить webhook вручную
            try {
                transcribatorBot.clearWebhook();
                log.info("🧹 Webhook очищен");
            } catch (Exception webhookException) {
                log.info("ℹ️ Webhook не был установлен (нормально при первом запуске)");
            }
            
            // Теперь регистрируем бота
            telegramBotsApi.registerBot(transcribatorBot);
            log.info("✅ Telegram бот успешно зарегистрирован: {}", transcribatorBot.getBotUsername());
            
        } catch (TelegramApiException e) {
            log.error("❌ Ошибка регистрации Telegram бота: {}", e.getMessage());
            
            // Выводим подробную информацию об ошибке
            if (e.getMessage().contains("Unauthorized")) {
                log.error("🔑 Проверьте правильность токена бота в конфигурации");
            } else if (e.getMessage().contains("Bad Request")) {
                log.error("📝 Проверьте правильность имени пользователя бота");
            } else if (e.getMessage().contains("Error removing old webhook")) {
                log.info("ℹ️ Игнорируем ошибку webhook - бот должен работать");
                return;
            }
            
            // Не останавливаем приложение, чтобы можно было исправить конфигурацию
            log.warn("⚠️ Приложение продолжит работу, но бот может не функционировать");
        }
    }
}
