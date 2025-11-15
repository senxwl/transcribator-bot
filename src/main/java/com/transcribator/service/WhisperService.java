package com.transcribator.service;

import com.transcribator.config.WhisperProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Сервис для работы с локальным Whisper
 * 
 * Основные функции:
 * - Конвертация аудио/видео файлов через ffmpeg
 * - Вызов whisper.cpp для распознавания речи
 * - Обработка результатов и очистка временных файлов
 * 
 * ВАЖНО: Требует установленные whisper.cpp и ffmpeg
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WhisperService {
    
    private final WhisperProperties whisperProperties;
    
    /**
     * Основной метод для транскрибации аудио/видео файла
     * 
     * @param inputFile входной файл (любой аудио/видео формат)
     * @return распознанный текст
     * @throws Exception если произошла ошибка при обработке
     */
    public String transcribeFile(File inputFile) throws Exception {
        log.info("🎤 Начинаю транскрибацию файла: {}", inputFile.getName());
        
        // Проверяем размер файла
        validateFileSize(inputFile);
        
        // Создаём временную директорию если не существует
        createTempDirectoryIfNotExists();
        
        // Конвертируем файл в WAV формат для Whisper
        File wavFile = convertToWav(inputFile);
        
        try {
            // Вызываем Whisper для распознавания
            String transcription = runWhisperTranscription(wavFile);
            
            log.info("✅ Транскрибация завершена успешно");
            return transcription.trim();
            
        } finally {
            // Очищаем временные файлы
            cleanupTempFile(wavFile);
        }
    }
    
    /**
     * Проверяет размер файла на соответствие лимитам
     */
    private void validateFileSize(File file) throws Exception {
        long fileSizeInMB = file.length() / (1024 * 1024);
        
        if (fileSizeInMB > whisperProperties.getMaxFileSize()) {
            throw new Exception(String.format(
                "Файл слишком большой: %d MB. Максимальный размер: %d MB", 
                fileSizeInMB, whisperProperties.getMaxFileSize()
            ));
        }
        
        log.debug("📁 Размер файла: {} MB", fileSizeInMB);
    }
    
    /**
     * Создаёт временную директорию если она не существует
     */
    private void createTempDirectoryIfNotExists() throws Exception {
        Path tempDir = Paths.get(whisperProperties.getTempDir());
        
        if (!Files.exists(tempDir)) {
            Files.createDirectories(tempDir);
            log.info("📂 Создана временная директория: {}", tempDir.toAbsolutePath());
        }
    }
    
    /**
     * Конвертирует входной файл в WAV формат через ffmpeg
     * 
     * Почему WAV:
     * - Whisper лучше всего работает с несжатыми форматами
     * - WAV обеспечивает максимальное качество распознавания
     * - Стандартные параметры: 16kHz, mono, 16-bit
     */
    private File convertToWav(File inputFile) throws Exception {
        String outputFileName = "temp_" + System.currentTimeMillis() + ".wav";
        File outputFile = new File(whisperProperties.getTempDir(), outputFileName);
        
        // Команда ffmpeg для конвертации в оптимальный для Whisper формат
        ProcessBuilder processBuilder = new ProcessBuilder(
            "ffmpeg",
            "-i", inputFile.getAbsolutePath(),  // входной файл
            "-ar", "16000",                     // частота дискретизации 16kHz
            "-ac", "1",                         // моно канал
            "-c:a", "pcm_s16le",               // кодек PCM 16-bit
            "-y",                               // перезаписать если файл существует
            outputFile.getAbsolutePath()        // выходной файл
        );
        
        log.info("🔄 Конвертирую файл в WAV формат...");
        
        Process process = processBuilder.start();
        
        // Читаем вывод ffmpeg для логирования
        String errorOutput = readProcessOutput(process.getErrorStream());
        
        boolean finished = process.waitFor(60, TimeUnit.SECONDS);
        
        if (!finished) {
            process.destroyForcibly();
            throw new Exception("Таймаут при конвертации файла");
        }
        
        if (process.exitValue() != 0) {
            throw new Exception("Ошибка конвертации файла: " + errorOutput);
        }
        
        log.info("✅ Файл успешно конвертирован в WAV");
        return outputFile;
    }
    
    /**
     * Запускает whisper.cpp для распознавания речи
     * 
     * Параметры оптимизированы для качества и скорости на M1 Pro:
     * - Используем модель base (хороший баланс скорость/качество)
     * - Включаем многопоточность
     * - Выводим только текст без временных меток
     */
    private String runWhisperTranscription(File wavFile) throws Exception {
        log.info("🧠 Запускаю Whisper для распознавания речи...");
        
        ProcessBuilder processBuilder = new ProcessBuilder(
            whisperProperties.getExecutablePath(),
            "-m", whisperProperties.getModelPath(),    // путь к модели
            "-f", wavFile.getAbsolutePath(),           // входной файл
            "-t", "4",                                 // количество потоков (оптимально для M1 Pro)
            "-l", "auto",                              // автоопределение языка
            "--output-txt",                            // вывод в текстовый формат
            "--no-timestamps"                          // без временных меток
        );
        
        // Устанавливаем рабочую директорию для вывода результата
        processBuilder.directory(new File(whisperProperties.getTempDir()));
        
        Process process = processBuilder.start();
        
        // Читаем вывод процесса
        String output = readProcessOutput(process.getInputStream());
        String errorOutput = readProcessOutput(process.getErrorStream());
        
        boolean finished = process.waitFor(120, TimeUnit.SECONDS);
        
        if (!finished) {
            process.destroyForcibly();
            throw new Exception("Таймаут при распознавании речи");
        }
        
        if (process.exitValue() != 0) {
            throw new Exception("Ошибка Whisper: " + errorOutput);
        }
        
        // Whisper создаёт файл с результатом, читаем его
        String baseFileName = wavFile.getName().replaceAll("\\.[^.]+$", "");
        File transcriptionFile = new File(whisperProperties.getTempDir(), baseFileName + ".txt");
        
        if (!transcriptionFile.exists()) {
            // Если файл не создался, возвращаем вывод процесса
            return output;
        }
        
        String transcription = Files.readString(transcriptionFile.toPath());
        
        // Удаляем файл с результатом
        transcriptionFile.delete();
        
        return transcription;
    }
    
    /**
     * Читает вывод процесса в строку
     */
    private String readProcessOutput(InputStream inputStream) throws IOException {
        StringBuilder output = new StringBuilder();
        
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
        }
        
        return output.toString();
    }
    
    /**
     * Удаляет временный файл
     */
    private void cleanupTempFile(File file) {
        if (file != null && file.exists()) {
            boolean deleted = file.delete();
            if (deleted) {
                log.debug("🗑️ Временный файл удалён: {}", file.getName());
            } else {
                log.warn("⚠️ Не удалось удалить временный файл: {}", file.getName());
            }
        }
    }
}
