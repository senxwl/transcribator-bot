package com.transcribator.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.transcribator.config.OllamaProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Сервис для работы с локальным Ollama
 * 
 * Основные функции:
 * - Форматирование и улучшение распознанного текста
 * - Исправление ошибок транскрибации
 * - Структурирование текста
 * 
 * Использует модель llama3.1:8b-instruct - оптимальную для M1 Pro:
 * - Быстрая обработка (2-5 сек на запрос)
 * - Хорошее качество форматирования
 * - Умеренное потребление RAM (~4-5GB)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OllamaService {
    
    private final OllamaProperties ollamaProperties;
    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    
    /**
     * Форматирует и улучшает распознанный текст
     * 
     * @param rawText сырой текст от Whisper
     * @return отформатированный и улучшенный текст
     */
    public String formatText(String rawText) {
        log.info("🤖 Начинаю форматирование текста через Ollama...");
        
        try {
            // Проверяем доступность Ollama
            if (!isOllamaAvailable()) {
                log.warn("⚠️ Ollama недоступна, возвращаю исходный текст");
                return rawText;
            }
            
            // Создаём промпт для форматирования
            String prompt = createFormattingPrompt(rawText);
            
            // Отправляем запрос к Ollama
            String formattedText = sendOllamaRequest(prompt);
            
            log.info("✅ Текст успешно отформатирован");
            return formattedText;
            
        } catch (Exception e) {
            log.error("❌ Ошибка при форматировании текста: {}", e.getMessage());
            log.info("🔄 Возвращаю исходный текст");
            return rawText;
        }
    }
    
    /**
     * Проверяет доступность Ollama сервера
     */
    private boolean isOllamaAvailable() {
        try {
            webClient.get()
                .uri("/api/tags")
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(5))
                .block();
            
            log.debug("✅ Ollama сервер доступен");
            return true;
            
        } catch (Exception e) {
            log.warn("⚠️ Ollama сервер недоступен: {}", e.getMessage());
            return false;
        }
    }
    
    /**
     * Создаёт промпт для форматирования текста
     * 
     * Промпт оптимизирован для:
     * - Исправления ошибок транскрибации
     * - Добавления пунктуации
     * - Структурирования текста
     * - Сохранения смысла
     */
    private String createFormattingPrompt(String rawText) {
        return String.format("""
            Ты - эксперт по обработке и форматированию текста. Твоя задача - улучшить текст, полученный от системы распознавания речи, сохранив его исходный язык.
            
            ГЛАВНЫЕ ЗАДАЧИ:
            1. ОПРЕДЕЛИ язык исходного текста и используй ТОЛЬКО этот язык
            2. Исправь ошибки распознавания речи
            3. Добавь правильную пунктуацию (точки, запятые, вопросительные и восклицательные знаки)
            4. Разбей текст на логические абзацы
            5. Исправь грамматические и орфографические ошибки
            6. Улучши читаемость, сохранив весь смысл
            
            СТРОГИЕ ПРАВИЛА:
            - НИКОГДА не переводи текст на другой язык
            - НЕ добавляй новую информацию или факты
            - НЕ удаляй важные детали или имена
            - НЕ меняй стиль речи (формальный/неформальный)
            - Сохраняй все числа, даты, имена собственные
            - Если текст на русском - отвечай на русском
            - Если текст на английском - отвечай на английском
            - Если текст на другом языке - сохраняй этот язык
            
            ИСХОДНЫЙ ТЕКСТ:
            %s
            
            ОТФОРМАТИРОВАННЫЙ ТЕКСТ НА ТОМ ЖЕ ЯЗЫКЕ:
            """, rawText);
    }
    
    /**
     * Отправляет запрос к Ollama API
     */
    private String sendOllamaRequest(String prompt) throws Exception {
        // Подготавливаем тело запроса
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", ollamaProperties.getModel());
        requestBody.put("prompt", prompt);
        requestBody.put("stream", false);  // Получаем полный ответ сразу
        
        // Параметры генерации оптимизированные для форматирования
        Map<String, Object> options = new HashMap<>();
        options.put("temperature", 0.1);      // Очень низкая креативность для максимальной точности
        options.put("top_p", 0.8);           // Фокус на наиболее вероятных токенах
        options.put("top_k", 20);            // Ограничиваем выбор токенов для стабильности
        options.put("repeat_penalty", 1.1);   // Избегаем повторений
        options.put("num_predict", 2000);     // Максимальная длина ответа
        requestBody.put("options", options);
        
        log.debug("📤 Отправляю запрос к Ollama...");
        
        try {
            String response = webClient.post()
                .uri("/api/generate")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(ollamaProperties.getTimeout()))
                .block();
            
            // Парсим ответ JSON
            JsonNode responseNode = objectMapper.readTree(response);
            String generatedText = responseNode.get("response").asText();
            
            log.debug("📥 Получен ответ от Ollama");
            return generatedText.trim();
            
        } catch (WebClientResponseException e) {
            throw new Exception("Ошибка HTTP при обращении к Ollama: " + e.getStatusCode() + " - " + e.getResponseBodyAsString());
        } catch (Exception e) {
            throw new Exception("Ошибка при обращении к Ollama: " + e.getMessage());
        }
    }
    
    /**
     * Проверяет, установлена ли нужная модель в Ollama
     */
    public boolean isModelAvailable() {
        try {
            String response = webClient.get()
                .uri("/api/tags")
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(10))
                .block();
            
            JsonNode responseNode = objectMapper.readTree(response);
            JsonNode models = responseNode.get("models");
            
            if (models != null && models.isArray()) {
                for (JsonNode model : models) {
                    String modelName = model.get("name").asText();
                    if (modelName.contains(ollamaProperties.getModel())) {
                        log.info("✅ Модель {} найдена в Ollama", ollamaProperties.getModel());
                        return true;
                    }
                }
            }
            
            log.warn("⚠️ Модель {} не найдена в Ollama", ollamaProperties.getModel());
            return false;
            
        } catch (Exception e) {
            log.error("❌ Ошибка при проверке модели: {}", e.getMessage());
            return false;
        }
    }
    
    /**
     * Получает информацию о доступных моделях
     */
    public String getAvailableModels() {
        try {
            String response = webClient.get()
                .uri("/api/tags")
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(10))
                .block();
            
            JsonNode responseNode = objectMapper.readTree(response);
            JsonNode models = responseNode.get("models");
            
            StringBuilder modelsList = new StringBuilder("Доступные модели в Ollama:\n");
            
            if (models != null && models.isArray()) {
                for (JsonNode model : models) {
                    String modelName = model.get("name").asText();
                    modelsList.append("- ").append(modelName).append("\n");
                }
            } else {
                modelsList.append("Модели не найдены");
            }
            
            return modelsList.toString();
            
        } catch (Exception e) {
            return "Ошибка при получении списка моделей: " + e.getMessage();
        }
    }
}
