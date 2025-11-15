#!/bin/bash

# Скрипт запуска для Docker контейнера

echo "🚀 Запуск Telegram Transcribator Bot в Docker..."

# Запуск Ollama в фоне
echo "🤖 Запуск Ollama сервера..."
ollama serve &
OLLAMA_PID=$!

# Ожидание запуска Ollama
echo "⏳ Ожидание запуска Ollama..."
sleep 10

# Скачивание модели LLaMA (если не существует)
echo "📥 Проверка модели LLaMA..."
if ! ollama list | grep -q "llama3.1:8b"; then
    echo "📥 Скачивание модели llama3.1:8b..."
    ollama pull llama3.1:8b
    echo "✅ Модель скачана"
else
    echo "✅ Модель уже установлена"
fi

# Проверка модели Whisper
if [ ! -f "/app/models/ggml-base.bin" ]; then
    echo "❌ Модель Whisper не найдена!"
    exit 1
fi

echo "✅ Все модели готовы"

# Запуск Spring Boot приложения
echo "🚀 Запуск Spring Boot приложения..."
exec java -jar \
    -Xmx4g \
    -Dspring.profiles.active=production \
    -Djava.security.egd=file:/dev/./urandom \
    app.jar
