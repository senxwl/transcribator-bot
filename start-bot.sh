#!/bin/bash

# 🤖 Скрипт запуска Transcribator Bot в GitHub Codespaces

set -e

echo "🚀 Запуск Telegram Transcribator Bot..."

# Проверка .env файла
if [ ! -f ".env" ]; then
    echo "❌ Файл .env не найден!"
    echo "📝 Скопируйте .env.example в .env и настройте токены"
    exit 1
fi

# Проверка токенов
if grep -q "your_bot_token" .env; then
    echo "❌ Токены не настроены в .env файле!"
    echo "📝 Откройте .env и замените YOUR_BOT_TOKEN на реальный токен"
    exit 1
fi

# Проверка модели Whisper
if [ ! -f "models/ggml-base.bin" ]; then
    echo "📥 Модель Whisper не найдена, скачиваю..."
    mkdir -p models
    wget -O models/ggml-base.bin \
        https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.bin
    echo "✅ Модель Whisper скачана"
fi

# Проверка Whisper.cpp
if ! command -v whisper-cli &> /dev/null; then
    echo "❌ Whisper.cpp не установлен!"
    echo "🔧 Запустите установку: .devcontainer/setup.sh"
    exit 1
fi

# Запуск Ollama в фоне
echo "🤖 Запуск Ollama сервера..."
if ! pgrep -f "ollama serve" > /dev/null; then
    ollama serve > logs/ollama.log 2>&1 &
    OLLAMA_PID=$!
    echo "⏳ Ожидание запуска Ollama..."
    sleep 10
    
    # Проверка что Ollama запустилась
    if ! curl -s http://localhost:11434/api/tags > /dev/null; then
        echo "❌ Ollama не запустилась!"
        cat logs/ollama.log
        exit 1
    fi
    
    echo "✅ Ollama запущена (PID: $OLLAMA_PID)"
else
    echo "✅ Ollama уже запущена"
fi

# Скачивание модели LLaMA
echo "📥 Проверка модели LLaMA..."
if ! ollama list | grep -q "llama3.1:8b"; then
    echo "📥 Скачивание модели llama3.1:8b (это займет несколько минут)..."
    ollama pull llama3.1:8b
    echo "✅ Модель LLaMA скачана"
else
    echo "✅ Модель LLaMA уже установлена"
fi

# Сборка проекта
echo "🔨 Сборка проекта..."
mvn clean package -DskipTests -q

# Проверка что JAR создался
if [ ! -f target/transcribator-*.jar ]; then
    echo "❌ JAR файл не создался!"
    echo "🔧 Проверьте ошибки сборки: mvn clean package"
    exit 1
fi

# Создание директорий
mkdir -p temp logs

echo ""
echo "🎉 Все готово к запуску!"
echo "🚀 Запускаю Transcribator Bot..."
echo ""

# Запуск Spring Boot приложения
java -jar \
    -Xmx6g \
    -Dspring.profiles.active=codespaces \
    -Djava.security.egd=file:/dev/./urandom \
    target/transcribator-*.jar

echo "👋 Бот остановлен"
