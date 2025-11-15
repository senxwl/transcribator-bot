# 🎤 Telegram Transcribator Bot

Локальный Telegram-бот для транскрибации аудио и видео файлов в текст. Работает полностью оффлайн с использованием Whisper и Ollama.

## 🚀 Особенности

- **100% локальная работа** - никаких внешних API (кроме Telegram)
- **Whisper.cpp** для высококачественного распознавания речи
- **Ollama + llama3.1:8b-instruct** для форматирования текста
- **Поддержка множества форматов**: mp3, wav, m4a, ogg, mp4, mov, avi
- **Обработка голосовых сообщений** Telegram
- **Команды обработки**: /raw, /format, /txt
- **Оптимизировано для MacBook Pro M1**

## 📋 Требования

- **macOS** (оптимизировано для M1/M2)
- **Java 17+**
- **Maven 3.6+**
- **Homebrew**
- **Ollama** (уже установлена)
- **FFmpeg**
- **Whisper.cpp**

## 🛠 Установка

### 1. Установка зависимостей

```bash
# Установка FFmpeg
brew install ffmpeg

# Установка whisper.cpp
brew install whisper-cpp

# Проверка установки
which whisper
ffmpeg -version
```

### 2. Настройка Ollama

Поскольку Ollama уже установлена, нужно только скачать модель:

```bash
# Скачиваем оптимальную модель для M1 Pro
ollama pull llama3.1:8b-instruct

# Запускаем Ollama (если не запущена)
ollama serve
```

### 3. Создание Telegram бота

1. Найдите [@BotFather](https://t.me/BotFather) в Telegram
2. Отправьте команду `/newbot`
3. Следуйте инструкциям для создания бота
4. Сохраните полученный **токен** и **имя пользователя**

### 4. Конфигурация проекта

1. Скопируйте файл конфигурации:
```bash
cp .env.example .env
```

2. Отредактируйте `.env` файл:
```bash
# Telegram Bot Configuration
TELEGRAM_BOT_TOKEN=your_bot_token_here
TELEGRAM_BOT_USERNAME=your_bot_username_here

# Whisper Configuration
WHISPER_PATH=/opt/homebrew/bin/whisper
WHISPER_MODEL_PATH=./models/ggml-base.bin
WHISPER_TEMP_DIR=./temp
WHISPER_MAX_FILE_SIZE=50

# Ollama Configuration
OLLAMA_URL=http://localhost:11434
OLLAMA_MODEL=llama3.1:8b-instruct
OLLAMA_TIMEOUT=30
```

### 5. Сборка и запуск

```bash
# Сборка проекта
mvn clean package

# Запуск приложения
java -jar target/telegram-transcribator-bot-1.0.0.jar
```

Или через Maven:
```bash
mvn spring-boot:run
```

## 📱 Использование

### Основные команды

- `/start` - Приветствие и описание бота
- `/help` - Справка по командам
- `/status` - Статус системы (Ollama, Whisper)

### Команды обработки текста

- `/raw` - Получить исходный текст транскрибации
- `/format` - Отформатировать текст через ИИ
- `/txt` - Сохранить текст в файл

### Рабочий процесс

1. **Отправьте файл** - аудио, видео или голосовое сообщение
2. **Дождитесь обработки** - бот скачает файл и распознает речь
3. **Получите результат** - исходный текст и статистику
4. **Используйте команды** - для дополнительной обработки

### Поддерживаемые форматы

**Аудио:**
- MP3, WAV, M4A, OGG, FLAC
- Голосовые сообщения Telegram

**Видео:**
- MP4, MOV, AVI, MKV
- Извлекается только аудиодорожка

## 🔧 Настройка производительности

### Для MacBook Pro M1 Pro

Рекомендуемые настройки в `application.yml`:

```yaml
whisper:
  executable-path: /opt/homebrew/bin/whisper
  model-path: ./models/ggml-base.bin  # Оптимальная модель для M1
  max-file-size: 50                   # MB

ollama:
  model: llama3.1:8b-instruct         # Быстрая модель для M1
  timeout: 30                         # Секунды
```

### Оптимизация Whisper

Модель `base` обеспечивает лучший баланс скорость/качество:
- **Размер**: ~142 MB
- **Скорость**: 2-5x реального времени на M1 Pro
- **Качество**: Отличное для большинства задач

Для максимального качества используйте `large-v3`:
```bash
# В application.yml измените:
model-path: ./models/ggml-large-v3.bin
```

## 🐛 Устранение неполадок

### Проблемы с Whisper

```bash
# Проверка установки
whisper --help

# Если whisper не найден
brew reinstall whisper-cpp

# Проверка пути
which whisper
```

### Проблемы с Ollama

```bash
# Проверка статуса
ollama list

# Перезапуск сервиса
ollama serve

# Проверка модели
ollama run llama3.1:8b-instruct "Привет"
```

### Проблемы с FFmpeg

```bash
# Проверка установки
ffmpeg -version

# Переустановка
brew reinstall ffmpeg
```

### Логи приложения

Логи сохраняются в `./logs/transcribator-bot.log`:

```bash
# Просмотр логов в реальном времени
tail -f ./logs/transcribator-bot.log

# Поиск ошибок
grep ERROR ./logs/transcribator-bot.log
```

## 📊 Производительность

### Время обработки на MacBook Pro M1 Pro

| Тип файла | Длительность | Время обработки |
|-----------|--------------|-----------------|
| Голосовое сообщение | 30 сек | ~10 сек |
| Аудио файл | 5 мин | ~45 сек |
| Видео файл | 10 мин | ~2 мин |

### Потребление ресурсов

- **RAM**: 4-6 GB (включая Ollama)
- **CPU**: 50-80% во время обработки
- **Диск**: ~500 MB (модели + временные файлы)

## 🔒 Безопасность

- **Локальная обработка** - файлы не покидают ваш компьютер
- **Временные файлы** - автоматически удаляются после обработки
- **Нет внешних API** - кроме Telegram Bot API
- **Открытый исходный код** - можете проверить весь код

## 🤝 Поддержка

### Частые вопросы

**Q: Бот не отвечает на сообщения**
A: Проверьте токен бота и убедитесь, что Ollama запущена

**Q: Ошибка "Whisper not found"**
A: Установите whisper.cpp через `brew install whisper-cpp`

**Q: Медленная обработка**
A: Используйте модель `base` вместо `large` для Whisper

**Q: Ошибки с русским языком**
A: Whisper автоматически определяет язык, дополнительная настройка не нужна

### Структура проекта

```
src/
├── main/
│   ├── java/com/transcribator/
│   │   ├── TranscribatorBotApplication.java  # Главный класс
│   │   ├── bot/
│   │   │   └── TranscribatorTelegramBot.java # Telegram бот
│   │   ├── config/                           # Конфигурация
│   │   │   ├── AppConfig.java
│   │   │   ├── BotConfig.java
│   │   │   ├── TelegramBotProperties.java
│   │   │   ├── WhisperProperties.java
│   │   │   └── OllamaProperties.java
│   │   └── service/                          # Бизнес-логика
│   │       ├── WhisperService.java           # Распознавание речи
│   │       ├── OllamaService.java            # ИИ форматирование
│   │       └── TextService.java              # Обработка текста
│   └── resources/
│       └── application.yml                   # Конфигурация Spring
├── temp/                                     # Временные файлы
├── logs/                                     # Логи приложения
└── models/                                   # Модели Whisper
```

## 📝 Лицензия

MIT License - используйте свободно для личных и коммерческих проектов.

---

**Создано с ❤️ для локальной транскрибации на macOS**
