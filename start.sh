#!/bin/bash

# 🚀 Скрипт запуска Telegram Transcribator Bot
# Автоматически проверяет зависимости и запускает бота

echo "🎤 Запуск Telegram Transcribator Bot..."

# Проверяем Java
if ! command -v java &> /dev/null; then
    echo "❌ Java не найдена. Установите Java 17+"
    exit 1
fi

# Проверяем Maven
if ! command -v mvn &> /dev/null; then
    echo "❌ Maven не найден. Установите Maven 3.6+"
    exit 1
fi

# Проверяем FFmpeg
if ! command -v ffmpeg &> /dev/null; then
    echo "❌ FFmpeg не найден. Установите: brew install ffmpeg"
    exit 1
fi

# Проверяем Whisper
if ! command -v whisper &> /dev/null; then
    echo "❌ Whisper не найден. Установите: brew install whisper-cpp"
    exit 1
fi

# Проверяем Ollama
if ! command -v ollama &> /dev/null; then
    echo "❌ Ollama не найдена. Установите Ollama"
    exit 1
fi

# Проверяем, запущена ли Ollama
if ! curl -s http://localhost:11434/api/tags > /dev/null 2>&1; then
    echo "🚀 Запускаю Ollama..."
    ollama serve &
    sleep 5
fi

# Проверяем модель
if ! ollama list | grep -q "llama3.1:8b-instruct"; then
    echo "📥 Скачиваю модель llama3.1:8b-instruct..."
    ollama pull llama3.1:8b-instruct
fi

# Создаём необходимые директории
mkdir -p temp logs models

# Проверяем конфигурацию
if [ ! -f ".env" ]; then
    echo "⚠️  Файл .env не найден. Скопируйте .env.example в .env и настройте токен бота"
    exit 1
fi

# Собираем проект если нужно
if [ ! -f "target/telegram-transcribator-bot-1.0.0.jar" ]; then
    echo "🔨 Собираю проект..."
    mvn clean package -DskipTests
fi

echo "✅ Все зависимости проверены"
echo "🚀 Запускаю бота..."

# Запускаем приложение
java -jar target/telegram-transcribator-bot-1.0.0.jar
