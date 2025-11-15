#!/bin/bash

# 🚀 Скрипт автозапуска при старте Codespace
# Выполняется каждый раз при запуске контейнера

echo "🔄 Автозапуск Transcribator Bot..."

# Проверка что модель Whisper скачана
if [ ! -f "/workspace/models/ggml-base.bin" ]; then
    echo "⏳ Ожидание скачивания модели Whisper..."
    while [ ! -f "/workspace/models/ggml-base.bin" ]; do
        sleep 5
        echo "⏳ Все еще скачиваю модель Whisper..."
    done
fi

echo "✅ Модель Whisper готова"

# Проверка .env файла
if [ ! -f "/workspace/.env" ]; then
    echo "⚠️  .env файл не найден, создаю из примера..."
    cp /workspace/.env.example /workspace/.env
fi

# Проверка токенов
if grep -q "your_bot_token" /workspace/.env; then
    echo "⚠️  ВНИМАНИЕ: Настройте токены в .env файле!"
    echo "📝 Откройте .env и замените YOUR_BOT_TOKEN на реальный токен"
fi

echo "🎯 Готов к запуску! Используйте команду: ./start-bot.sh"
