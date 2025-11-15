# 🚀 ПОЛНАЯ ИНСТРУКЦИЯ: ДЕПЛОЙ В GITHUB CODESPACES

## 🎯 Преимущества
- ✅ **60 часов/месяц бесплатно** (2 часа в день)
- ✅ **4 CPU + 8GB RAM** - достаточно для полного бота
- ✅ **Без привязки карты** - только GitHub аккаунт
- ✅ **Автоматический деплой** - все настроено
- ✅ **Постоянные данные** - модели сохраняются

## 📋 ПОШАГОВАЯ ИНСТРУКЦИЯ

### 1. Подготовка репозитория
```bash
# Создайте репозиторий на GitHub
git init
git add .
git commit -m "Initial commit"
git remote add origin https://github.com/YOUR_USERNAME/transcribator-bot.git
git push -u origin main
```

### 2. Создание .devcontainer
```json
// .devcontainer/devcontainer.json
{
  "name": "Transcribator Bot",
  "image": "mcr.microsoft.com/devcontainers/java:17",
  "features": {
    "ghcr.io/devcontainers/features/docker-in-docker:2": {}
  },
  "customizations": {
    "vscode": {
      "extensions": [
        "vscjava.vscode-java-pack"
      ]
    }
  },
  "postCreateCommand": "bash .devcontainer/setup.sh",
  "forwardPorts": [8081, 11434],
  "portsAttributes": {
    "8081": {
      "label": "Bot API",
      "onAutoForward": "notify"
    }
  }
}
```

### 3. Скрипт установки
```bash
#!/bin/bash
# .devcontainer/setup.sh

echo "🚀 Настройка Transcribator Bot в Codespaces..."

# Установка FFmpeg
sudo apt-get update
sudo apt-get install -y ffmpeg

# Установка Ollama
curl -fsSL https://ollama.ai/install.sh | sh

# Установка Whisper.cpp
git clone https://github.com/ggerganov/whisper.cpp.git /tmp/whisper.cpp
cd /tmp/whisper.cpp
make
sudo cp main /usr/local/bin/whisper-cli

# Создание директорий
mkdir -p models temp

# Скачивание модели Whisper (в фоне)
nohup wget -O models/ggml-base.bin \
  https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.bin &

echo "✅ Установка завершена!"
echo "🔧 Настройте .env файл с вашими токенами"
echo "🚀 Запустите: ./start-codespaces.sh"
```

### 4. Скрипт запуска
```bash
#!/bin/bash
# start-codespaces.sh

echo "🚀 Запуск Transcribator Bot в Codespaces..."

# Запуск Ollama в фоне
ollama serve &
sleep 10

# Скачивание модели LLaMA
if ! ollama list | grep -q "llama3.1:8b"; then
    echo "📥 Скачивание модели LLaMA..."
    ollama pull llama3.1:8b
fi

# Сборка и запуск Spring Boot
mvn clean package -DskipTests
java -jar target/transcribator-*.jar
```

## 🔧 Настройка

### 1. Откройте Codespace
1. Перейдите в ваш GitHub репозиторий
2. Нажмите "Code" → "Codespaces" → "Create codespace"
3. Дождитесь загрузки (5-10 минут)

### 2. Настройте токены
```bash
# В терминале Codespaces
cp .env.example .env
nano .env
# Введите ваши токены
```

### 3. Запустите бота
```bash
chmod +x start-codespaces.sh
./start-codespaces.sh
```

## 💡 Советы по экономии времени

### Автозапуск при открытии
```json
// .vscode/tasks.json
{
  "version": "2.0.0",
  "tasks": [
    {
      "label": "Start Bot",
      "type": "shell",
      "command": "./start-codespaces.sh",
      "group": "build",
      "runOptions": {
        "runOn": "folderOpen"
      }
    }
  ]
}
```

### Сохранение состояния
```bash
# Создайте скрипт для быстрого восстановления
echo "#!/bin/bash
ollama serve &
sleep 5
java -jar target/transcribator-*.jar" > quick-start.sh
chmod +x quick-start.sh
```

## ⏰ Управление временем

**60 часов = 2 часа в день**

### Стратегии экономии:
1. **Останавливайте Codespace** когда не используете
2. **Используйте prebuilds** для быстрого старта
3. **Настройте автоматическую остановку** через 30 минут

### Мониторинг использования:
```bash
# Проверка времени работы
uptime

# Автоматическая остановка через 2 часа
echo "sudo shutdown -h +120" >> ~/.bashrc
```

## 🔄 Альтернативы при исчерпании лимита

1. **Создайте новый GitHub аккаунт**
2. **Используйте GitPod** (50 часов/месяц)
3. **Переходите на локальную разработку**

## ✅ Готово!

Ваш бот будет работать в облаке GitHub бесплатно!

**Время настройки**: 15-20 минут  
**Время работы**: 60 часов/месяц  
**Стоимость**: $0
