package com.transcribator.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Сервис для обработки текста и создания файлов
 * 
 * Основные функции:
 * - Сохранение текста в .txt файлы
 * - Форматирование имён файлов
 * - Управление временными файлами
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TextService {
    
    private final OllamaService ollamaService;
    
    /**
     * Обрабатывает текст согласно команде пользователя
     * 
     * @param text исходный текст
     * @param command команда обработки (/raw, /format, /txt)
     * @return обработанный текст
     */
    public String processText(String text, String command) {
        log.info("📝 Обрабатываю текст с командой: {}", command);
        
        switch (command.toLowerCase()) {
            case "/raw":
                // Возвращаем текст как есть
                return text;
                
            case "/format":
                // Форматируем через Ollama
                return ollamaService.formatText(text);
                
            case "/txt":
                // Для команды /txt возвращаем исходный текст
                // Файл будет создан отдельно в методе createTextFile
                return text;
                
            default:
                // По умолчанию возвращаем исходный текст
                log.warn("⚠️ Неизвестная команда: {}, возвращаю исходный текст", command);
                return text;
        }
    }
    
    /**
     * Создаёт .txt файл с текстом
     * 
     * @param text текст для сохранения
     * @param originalFileName имя исходного файла (для генерации имени)
     * @return созданный файл
     * @throws IOException если произошла ошибка при создании файла
     */
    public File createTextFile(String text, String originalFileName) throws IOException {
        log.info("💾 Создаю текстовый файл...");
        
        // Генерируем имя файла
        String fileName = generateFileName(originalFileName);
        
        // Создаём временную директорию если не существует
        File tempDir = new File("./temp");
        if (!tempDir.exists()) {
            tempDir.mkdirs();
        }
        
        // Создаём файл
        File textFile = new File(tempDir, fileName);
        
        // Записываем текст в файл
        try (FileWriter writer = new FileWriter(textFile, java.nio.charset.StandardCharsets.UTF_8)) {
            writer.write(text);
        }
        
        log.info("✅ Текстовый файл создан: {}", textFile.getName());
        return textFile;
    }
    
    /**
     * Генерирует имя для текстового файла
     * 
     * Формат: transcription_YYYYMMDD_HHMMSS.txt
     * Если есть исходное имя файла, добавляем его: transcription_originalname_YYYYMMDD_HHMMSS.txt
     */
    private String generateFileName(String originalFileName) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
        String timestamp = LocalDateTime.now().format(formatter);
        
        if (originalFileName != null && !originalFileName.isEmpty()) {
            // Убираем расширение из исходного имени
            String baseName = originalFileName.replaceAll("\\.[^.]+$", "");
            // Убираем специальные символы
            baseName = baseName.replaceAll("[^a-zA-Z0-9а-яА-Я_-]", "_");
            
            return String.format("transcription_%s_%s.txt", baseName, timestamp);
        } else {
            return String.format("transcription_%s.txt", timestamp);
        }
    }
    
    /**
     * Очищает временные файлы старше указанного времени
     * 
     * @param maxAgeMinutes максимальный возраст файлов в минутах
     */
    public void cleanupOldFiles(int maxAgeMinutes) {
        log.info("🧹 Очищаю старые временные файлы...");
        
        File tempDir = new File("./temp");
        if (!tempDir.exists()) {
            return;
        }
        
        long maxAgeMillis = maxAgeMinutes * 60 * 1000L;
        long currentTime = System.currentTimeMillis();
        
        File[] files = tempDir.listFiles();
        if (files != null) {
            int deletedCount = 0;
            
            for (File file : files) {
                if (file.isFile() && (currentTime - file.lastModified()) > maxAgeMillis) {
                    if (file.delete()) {
                        deletedCount++;
                        log.debug("🗑️ Удалён старый файл: {}", file.getName());
                    }
                }
            }
            
            if (deletedCount > 0) {
                log.info("✅ Удалено {} старых файлов", deletedCount);
            }
        }
    }
    
    /**
     * Получает размер текста в символах и примерное время чтения
     */
    public String getTextStats(String text) {
        if (text == null || text.isEmpty()) {
            return "Текст пустой";
        }
        
        int charCount = text.length();
        int wordCount = text.trim().split("\\s+").length;
        
        // Примерная скорость чтения: 200 слов в минуту
        int readingTimeMinutes = Math.max(1, wordCount / 200);
        
        return String.format("📊 Статистика:\n" +
                "• Символов: %d\n" +
                "• Слов: %d\n" +
                "• Время чтения: ~%d мин", 
                charCount, wordCount, readingTimeMinutes);
    }
    
    /**
     * Проверяет, является ли текст слишком длинным для Telegram сообщения
     * 
     * @param text текст для проверки
     * @return true если текст нужно разбить на части
     */
    public boolean isTextTooLong(String text) {
        // Telegram ограничивает сообщения 4096 символами
        // Оставляем запас для форматирования
        return text != null && text.length() > 4000;
    }
    
    /**
     * Разбивает длинный текст на части для отправки в Telegram
     * 
     * @param text исходный текст
     * @return массив частей текста
     */
    public String[] splitTextForTelegram(String text) {
        if (text == null || text.length() <= 4000) {
            return new String[]{text};
        }
        
        // Разбиваем по абзацам, если возможно
        String[] paragraphs = text.split("\n\n");
        
        java.util.List<String> parts = new java.util.ArrayList<>();
        StringBuilder currentPart = new StringBuilder();
        
        for (String paragraph : paragraphs) {
            // Если добавление абзаца превысит лимит
            if (currentPart.length() + paragraph.length() + 2 > 4000) {
                if (currentPart.length() > 0) {
                    parts.add(currentPart.toString());
                    currentPart = new StringBuilder();
                }
                
                // Если сам абзац слишком длинный, разбиваем по предложениям
                if (paragraph.length() > 4000) {
                    String[] sentences = paragraph.split("\\. ");
                    for (String sentence : sentences) {
                        if (currentPart.length() + sentence.length() + 2 > 4000) {
                            if (currentPart.length() > 0) {
                                parts.add(currentPart.toString());
                                currentPart = new StringBuilder();
                            }
                        }
                        currentPart.append(sentence).append(". ");
                    }
                } else {
                    currentPart.append(paragraph).append("\n\n");
                }
            } else {
                currentPart.append(paragraph).append("\n\n");
            }
        }
        
        if (currentPart.length() > 0) {
            parts.add(currentPart.toString());
        }
        
        return parts.toArray(new String[0]);
    }
}
