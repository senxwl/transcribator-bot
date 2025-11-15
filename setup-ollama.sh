#!/bin/bash

# 🤖 Скрипт настройки Ollama для Transcribator Bot

echo "🤖 Настройка Ollama для Transcribator Bot..."

# Проверяем, установлена ли Ollama
if ! command -v ollama &> /dev/null; then
    echo "❌ Ollama не найдена. Установите Ollama с официального сайта: https://ollama.ai"
    exit 1
fi

echo "✅ Ollama найдена"

# Проверяем, запущена ли Ollama
if ! curl -s http://localhost:11434/api/tags > /dev/null 2>&1; then
    echo "🚀 Запускаю Ollama сервер..."
    ollama serve &
    sleep 5
    
    # Проверяем снова
    if ! curl -s http://localhost:11434/api/tags > /dev/null 2>&1; then
        echo "❌ Не удалось запустить Ollama сервер"
        exit 1
    fi
fi

echo "✅ Ollama сервер запущен"

# Проверяем, установлена ли нужная модель
if ollama list | grep -q "llama3.1:8b-instruct"; then
    echo "✅ Модель llama3.1:8b-instruct уже установлена"
else
    echo "📥 Скачиваю модель llama3.1:8b-instruct (это может занять несколько минут)..."
    ollama pull llama3.1:8b-instruct
    
    if [ $? -eq 0 ]; then
        echo "✅ Модель llama3.1:8b-instruct успешно скачана"
    else
        echo "❌ Ошибка при скачивании модели"
        exit 1
    fi
fi

# Тестируем модель
echo "🧪 Тестирую модель..."
test_response=$(ollama run llama3.1:8b-instruct "Привет" 2>/dev/null | head -1)

if [ -n "$test_response" ]; then
    echo "✅ Модель работает корректно"
    echo "📝 Тестовый ответ: $test_response"
else
    echo "⚠️ Модель установлена, но тест не прошёл. Возможно, нужно время на инициализацию."
fi

echo ""
echo "🎉 Настройка Ollama завершена!"
echo "💡 Теперь можете запускать бота: ./start.sh"
