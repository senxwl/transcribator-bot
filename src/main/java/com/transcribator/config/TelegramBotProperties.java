package com.transcribator.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;

/**
 * Конфигурационные свойства для Telegram бота
 * 
 * Этот класс автоматически маппит свойства из application.yml
 * и обеспечивает их валидацию при старте приложения
 */
@Data
@Component
@Validated
@ConfigurationProperties(prefix = "telegram.bot")
public class TelegramBotProperties {
    
    /**
     * Имя пользователя бота (без @)
     * Получается при создании бота через @BotFather
     */
    @NotBlank(message = "Имя пользователя бота не может быть пустым")
    private String username;
    
    /**
     * Токен бота для доступа к Telegram Bot API
     * Получается при создании бота через @BotFather
     */
    @NotBlank(message = "Токен бота не может быть пустым")
    private String token;
}
