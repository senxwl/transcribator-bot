#!/bin/bash

# 🚀 Скрипт установки Transcribator Bot в GitHub Codespaces
# Выполняется один раз при создании контейнера

set -e

echo "🚀 Начинаю установку Transcribator Bot..."

# Обновление системы
echo "📦 Обновление системы..."
sudo apt-get update -qq

# Установка системных зависимостей
echo "🔧 Установка зависимостей..."
sudo apt-get install -y \
    ffmpeg \
    wget \
    curl \
    build-essential \
    cmake \
    git \
    htop \
    tree \
    jq

# Установка Ollama
echo "🤖 Установка Ollama..."
if ! command -v ollama &> /dev/null; then
    curl -fsSL https://ollama.ai/install.sh | sh
    echo "✅ Ollama установлена"
else
    echo "✅ Ollama уже установлена"
fi

# Компиляция Whisper.cpp
echo "🎤 Установка Whisper.cpp..."
if [ ! -f "/usr/local/bin/whisper-cli" ]; then
    cd /tmp
    git clone https://github.com/ggerganov/whisper.cpp.git
    cd whisper.cpp
    make -j$(nproc)
    sudo cp main /usr/local/bin/whisper-cli
    sudo chmod +x /usr/local/bin/whisper-cli
    cd /workspace
    rm -rf /tmp/whisper.cpp
    echo "✅ Whisper.cpp установлен"
else
    echo "✅ Whisper.cpp уже установлен"
fi

# Создание директорий
echo "📁 Создание директорий..."
mkdir -p /workspace/models /workspace/temp /workspace/logs

# Скачивание модели Whisper (в фоне для ускорения)
echo "📥 Запуск скачивания модели Whisper..."
if [ ! -f "/workspace/models/ggml-base.bin" ]; then
    nohup wget -q -O /workspace/models/ggml-base.bin \
        https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.bin \
        > /workspace/logs/whisper-download.log 2>&1 &
    echo "⏳ Модель Whisper скачивается в фоне..."
else
    echo "✅ Модель Whisper уже скачана"
fi

# Настройка прав доступа
sudo chown -R vscode:vscode /workspace/models /workspace/temp /workspace/logs

# Создание .env файла если не существует
if [ ! -f "/workspace/.env" ]; then
    echo "📝 Создание .env файла..."
    cp /workspace/.env.example /workspace/.env
    echo "⚠️  ВАЖНО: Настройте токены в .env файле!"
fi

# Проверка Java
echo "☕ Проверка Java..."
java -version

echo ""
echo "🎉 Установка завершена!"
echo "📋 Следующие шаги:"
echo "   1. Настройте токены в .env файле"
echo "   2. Дождитесь скачивания модели Whisper"
echo "   3. Запустите: ./start-bot.sh"
echo ""
