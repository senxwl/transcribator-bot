package com.transcribator.bot;

import com.transcribator.config.TelegramBotProperties;
import com.transcribator.service.OllamaService;
import com.transcribator.service.TextService;
import com.transcribator.service.WhisperService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendDocument;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.*;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import jakarta.annotation.PostConstruct;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * Основной класс Telegram бота для транскрибации
 * 
 * Функциональность:
 * - Обработка аудио/видео файлов и голосовых сообщений
 * - Транскрибация через локальный Whisper
 * - Форматирование текста через Ollama
 * - Поддержка команд /txt, /format, /raw
 * - Отправка результатов в виде текста или файлов
 */
@Slf4j
@Component
public class TranscribatorTelegramBot extends TelegramLongPollingBot {
    
    private final TelegramBotProperties botProperties;
    private final WhisperService whisperService;
    private final OllamaService ollamaService;
    private final TextService textService;
    
    // Хранилище последних транскрибаций для команд
    private final Map<Long, String> lastTranscriptions = new HashMap<>();
    
    public TranscribatorTelegramBot(TelegramBotProperties botProperties,
                                   WhisperService whisperService,
                                   OllamaService ollamaService,
                                   TextService textService) {
        super(botProperties.getToken());
        this.botProperties = botProperties;
        this.whisperService = whisperService;
        this.ollamaService = ollamaService;
        this.textService = textService;
    }
    
    @PostConstruct
    public void init() {
        log.info("🤖 Инициализация Telegram бота: {}", botProperties.getUsername());
        
        // Проверяем доступность Ollama
        if (ollamaService.isModelAvailable()) {
            log.info("✅ Ollama модель {} доступна", ollamaService.getAvailableModels());
        } else {
            log.warn("⚠️ Ollama модель недоступна. Форматирование будет отключено.");
        }
    }
    
    @Override
    public String getBotUsername() {
        return botProperties.getUsername();
    }
    
    @Override
    public String getBotToken() {
        return botProperties.getToken();
    }
    
    @Override
    public void onUpdateReceived(Update update) {
        try {
            if (update.hasMessage()) {
                handleMessage(update.getMessage());
            }
        } catch (Exception e) {
            log.error("❌ Ошибка при обработке обновления: {}", e.getMessage(), e);
        }
    }
    
    /**
     * Обрабатывает входящие сообщения
     */
    private void handleMessage(Message message) {
        Long chatId = message.getChatId();
        
        try {
            // Обработка команд
            if (message.hasText() && message.getText().startsWith("/")) {
                handleCommand(message);
                return;
            }
            
            // Обработка голосовых сообщений
            if (message.hasVoice()) {
                handleVoiceMessage(message);
                return;
            }
            
            // Обработка аудио файлов
            if (message.hasAudio()) {
                handleAudioMessage(message);
                return;
            }
            
            // Обработка видео файлов
            if (message.hasVideo()) {
                handleVideoMessage(message);
                return;
            }
            
            // Обработка документов (аудио/видео файлы как документы)
            if (message.hasDocument()) {
                handleDocumentMessage(message);
                return;
            }
            
            // Если ничего не подошло, отправляем справку
            sendHelpMessage(chatId);
            
        } catch (Exception e) {
            log.error("❌ Ошибка при обработке сообщения: {}", e.getMessage(), e);
            sendErrorMessage(chatId, "Произошла ошибка при обработке сообщения: " + e.getMessage());
        }
    }
    
    /**
     * Обрабатывает команды бота
     */
    private void handleCommand(Message message) throws TelegramApiException {
        String command = message.getText().toLowerCase();
        Long chatId = message.getChatId();
        
        switch (command) {
            case "/start":
                sendWelcomeMessage(chatId);
                break;
                
            case "/help":
                sendHelpMessage(chatId);
                break;
                
            case "/status":
                sendStatusMessage(chatId);
                break;
                
            case "/raw":
            case "/format":
            case "/txt":
                handleTextProcessingCommand(chatId, command);
                break;
                
            default:
                sendMessage(chatId, "❓ Неизвестная команда. Используйте /help для получения справки.");
        }
    }
    
    /**
     * Обрабатывает команды обработки текста (/raw, /format, /txt)
     */
    private void handleTextProcessingCommand(Long chatId, String command) throws TelegramApiException {
        String lastTranscription = lastTranscriptions.get(chatId);
        
        if (lastTranscription == null || lastTranscription.isEmpty()) {
            sendMessage(chatId, "❌ Нет сохранённой транскрибации. Сначала отправьте аудио или видео файл.");
            return;
        }
        
        sendMessage(chatId, "⏳ Обрабатываю текст...");
        
        try {
            String processedText = textService.processText(lastTranscription, command);
            
            if ("/txt".equals(command)) {
                // Создаём и отправляем файл
                File textFile = textService.createTextFile(processedText, "transcription");
                sendDocument(chatId, textFile, "📄 Транскрибация сохранена в файл");
                
                // Удаляем временный файл
                textFile.delete();
            } else {
                // Отправляем текст сообщением
                sendLongText(chatId, processedText);
            }
            
        } catch (Exception e) {
            log.error("❌ Ошибка при обработке команды {}: {}", command, e.getMessage(), e);
            sendErrorMessage(chatId, "Ошибка при обработке текста: " + e.getMessage());
        }
    }
    
    /**
     * Обрабатывает голосовые сообщения
     */
    private void handleVoiceMessage(Message message) throws TelegramApiException {
        log.info("🎤 Получено голосовое сообщение от пользователя {}", message.getFrom().getId());
        
        Voice voice = message.getVoice();
        processAudioFile(message.getChatId(), voice.getFileId(), "voice_message.ogg");
    }
    
    /**
     * Обрабатывает аудио файлы
     */
    private void handleAudioMessage(Message message) throws TelegramApiException {
        log.info("🎵 Получен аудио файл от пользователя {}", message.getFrom().getId());
        
        Audio audio = message.getAudio();
        String fileName = audio.getFileName() != null ? audio.getFileName() : "audio_file";
        processAudioFile(message.getChatId(), audio.getFileId(), fileName);
    }
    
    /**
     * Обрабатывает видео файлы
     */
    private void handleVideoMessage(Message message) throws TelegramApiException {
        log.info("🎬 Получен видео файл от пользователя {}", message.getFrom().getId());
        
        Video video = message.getVideo();
        String fileName = video.getFileName() != null ? video.getFileName() : "video_file.mp4";
        processAudioFile(message.getChatId(), video.getFileId(), fileName);
    }
    
    /**
     * Обрабатывает документы (могут быть аудио/видео файлами)
     */
    private void handleDocumentMessage(Message message) throws TelegramApiException {
        Document document = message.getDocument();
        String mimeType = document.getMimeType();
        String fileName = document.getFileName();
        
        // Проверяем, является ли документ аудио или видео файлом
        if (mimeType != null && (mimeType.startsWith("audio/") || mimeType.startsWith("video/"))) {
            log.info("📎 Получен медиа документ: {} от пользователя {}", fileName, message.getFrom().getId());
            processAudioFile(message.getChatId(), document.getFileId(), fileName);
        } else {
            sendMessage(message.getChatId(), "❌ Поддерживаются только аудио и видео файлы.");
        }
    }
    
    /**
     * Основной метод обработки аудио/видео файлов
     */
    private void processAudioFile(Long chatId, String fileId, String fileName) throws TelegramApiException {
        sendMessage(chatId, "⏳ Скачиваю и обрабатываю файл...");
        
        try {
            // Скачиваем файл
            File downloadedFile = downloadTelegramFile(fileId, fileName);
            
            sendMessage(chatId, "🎤 Распознаю речь...");
            
            // Транскрибируем через Whisper
            String transcription = whisperService.transcribeFile(downloadedFile);
            
            // Сохраняем транскрибацию для команд
            lastTranscriptions.put(chatId, transcription);
            
            // Удаляем скачанный файл
            downloadedFile.delete();
            
            if (transcription.isEmpty()) {
                sendMessage(chatId, "❌ Не удалось распознать речь в файле.");
                return;
            }
            
            // Отправляем результат
            String resultMessage = "✅ Транскрибация завершена!\n\n" + 
                                 textService.getTextStats(transcription) + "\n\n" +
                                 "Используйте команды:\n" +
                                 "• /raw - исходный текст\n" +
                                 "• /format - отформатированный текст\n" +
                                 "• /txt - сохранить в файл";
            
            sendMessage(chatId, resultMessage);
            
            // Отправляем сам текст
            sendLongText(chatId, transcription);
            
        } catch (Exception e) {
            log.error("❌ Ошибка при обработке файла: {}", e.getMessage(), e);
            sendErrorMessage(chatId, "Ошибка при обработке файла: " + e.getMessage());
        }
    }
    
    /**
     * Скачивает файл из Telegram
     */
    private File downloadTelegramFile(String fileId, String fileName) throws Exception {
        // Получаем информацию о файле
        GetFile getFile = new GetFile();
        getFile.setFileId(fileId);
        
        org.telegram.telegrambots.meta.api.objects.File telegramFile = execute(getFile);
        String filePath = telegramFile.getFilePath();
        
        // Создаём временную директорию
        File tempDir = new File("./temp");
        if (!tempDir.exists()) {
            tempDir.mkdirs();
        }
        
        // Скачиваем файл
        String fileUrl = "https://api.telegram.org/file/bot" + getBotToken() + "/" + filePath;
        File localFile = new File(tempDir, "download_" + System.currentTimeMillis() + "_" + fileName);
        
        try (InputStream in = new URL(fileUrl).openStream();
             FileOutputStream out = new FileOutputStream(localFile)) {
            
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
        }
        
        log.info("📥 Файл скачан: {}", localFile.getName());
        return localFile;
    }
    
    /**
     * Отправляет длинный текст, разбивая на части если необходимо
     */
    private void sendLongText(Long chatId, String text) throws TelegramApiException {
        if (textService.isTextTooLong(text)) {
            String[] parts = textService.splitTextForTelegram(text);
            
            for (int i = 0; i < parts.length; i++) {
                String partMessage = String.format("📄 Часть %d/%d:\n\n%s", i + 1, parts.length, parts[i]);
                sendMessage(chatId, partMessage);
            }
        } else {
            sendMessage(chatId, text);
        }
    }
    
    /**
     * Отправляет документ
     */
    private void sendDocument(Long chatId, File file, String caption) throws TelegramApiException {
        SendDocument sendDocument = new SendDocument();
        sendDocument.setChatId(chatId.toString());
        sendDocument.setDocument(new InputFile(file));
        sendDocument.setCaption(caption);
        
        execute(sendDocument);
        log.info("📤 Документ отправлен: {}", file.getName());
    }
    
    /**
     * Отправляет приветственное сообщение
     */
    private void sendWelcomeMessage(Long chatId) throws TelegramApiException {
        String welcomeText = """
            🎤 Добро пожаловать в Transcribator Bot!
            
            Я помогу вам транскрибировать аудио и видео файлы в текст.
            
            🔧 Возможности:
            • Распознавание речи из аудио/видео файлов
            • Обработка голосовых сообщений
            • Форматирование текста через ИИ
            • Сохранение результатов в файлы
            
            📝 Поддерживаемые форматы:
            • Аудио: mp3, wav, m4a, ogg
            • Видео: mp4, mov, avi
            • Голосовые сообщения Telegram
            
            Просто отправьте мне файл, и я его обработаю!
            """;
        
        sendMessage(chatId, welcomeText);
    }
    
    /**
     * Отправляет справочное сообщение
     */
    private void sendHelpMessage(Long chatId) throws TelegramApiException {
        String helpText = """
            📖 Справка по командам:
            
            /start - Приветствие и описание бота
            /help - Эта справка
            /status - Статус системы
            
            📝 Команды обработки текста:
            /raw - Получить исходный текст транскрибации
            /format - Отформатировать текст через ИИ
            /txt - Сохранить текст в файл
            
            💡 Как использовать:
            1. Отправьте аудио/видео файл или голосовое сообщение
            2. Дождитесь завершения транскрибации
            3. Используйте команды для обработки результата
            
            ⚡ Бот работает полностью локально!
            """;
        
        sendMessage(chatId, helpText);
    }
    
    /**
     * Отправляет сообщение о статусе системы
     */
    private void sendStatusMessage(Long chatId) throws TelegramApiException {
        StringBuilder status = new StringBuilder("🔧 Статус системы:\n\n");
        
        // Проверяем Ollama
        if (ollamaService.isModelAvailable()) {
            status.append("✅ Ollama: Доступна\n");
            status.append("🤖 Модель: ").append("llama3.1:8b-instruct").append("\n");
        } else {
            status.append("❌ Ollama: Недоступна\n");
        }
        
        // Информация о Whisper
        status.append("🎤 Whisper: Локальный\n");
        status.append("📁 Временная папка: ./temp\n");
        
        sendMessage(chatId, status.toString());
    }
    
    /**
     * Отправляет сообщение об ошибке
     */
    private void sendErrorMessage(Long chatId, String errorMessage) {
        try {
            sendMessage(chatId, "❌ " + errorMessage);
        } catch (TelegramApiException e) {
            log.error("❌ Не удалось отправить сообщение об ошибке: {}", e.getMessage());
        }
    }
    
    /**
     * Отправляет текстовое сообщение
     */
    private void sendMessage(Long chatId, String text) throws TelegramApiException {
        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText(text);
        
        execute(message);
    }
}
