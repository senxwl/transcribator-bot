# Dockerfile для Google Cloud Platform
FROM openjdk:17-jdk-slim

# Установка системных зависимостей
RUN apt-get update && apt-get install -y \
    curl \
    wget \
    ffmpeg \
    build-essential \
    cmake \
    git \
    && rm -rf /var/lib/apt/lists/*

# Создание рабочей директории
WORKDIR /app

# Установка Ollama
RUN curl -fsSL https://ollama.ai/install.sh | sh

# Установка Whisper.cpp
RUN git clone https://github.com/ggerganov/whisper.cpp.git /tmp/whisper.cpp \
    && cd /tmp/whisper.cpp \
    && make \
    && cp main /usr/local/bin/whisper-cli \
    && rm -rf /tmp/whisper.cpp

# Создание директорий
RUN mkdir -p /app/models /app/temp

# Скачивание модели Whisper
RUN wget -O /app/models/ggml-base.bin \
    https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.bin

# Копирование JAR файла
COPY target/transcribator-*.jar app.jar

# Копирование конфигурации
COPY .env.production .env

# Настройка переменных окружения
ENV SPRING_PROFILES_ACTIVE=production
ENV WHISPER_PATH=/usr/local/bin/whisper-cli
ENV WHISPER_MODEL_PATH=/app/models/ggml-base.bin
ENV WHISPER_TEMP_DIR=/app/temp
ENV OLLAMA_URL=http://localhost:11434

# Скрипт запуска
COPY docker-entrypoint.sh /docker-entrypoint.sh
RUN chmod +x /docker-entrypoint.sh

# Открытие портов
EXPOSE 8081 11434

# Запуск
ENTRYPOINT ["/docker-entrypoint.sh"]
