# 🪶 Облегченная версия бота для бесплатного хостинга

## 🎯 Концепция

Создать версию бота, которая работает на 512MB RAM и использует внешние API вместо локальных моделей.

## 🔄 Изменения архитектуры

### Вместо локального Whisper:
- **OpenAI Whisper API** ($0.006/мин)
- **AssemblyAI** (бесплатно до 5 часов/мес)
- **Deepgram** (бесплатно до 12,000 мин/год)

### Вместо локального Ollama:
- **OpenAI GPT-3.5** ($0.002/1K токенов)
- **Anthropic Claude** (бесплатно до лимита)
- **Google Gemini** (бесплатно до лимита)

## 💰 Экономика

**Стоимость на 100 часов аудио:**
- Whisper API: $36
- GPT-3.5 форматирование: ~$5
- **Итого**: ~$41/100 часов

**VS локальная версия:**
- Сервер $100/мес = $1200/год
- API $41/100 часов = ~$200/год при активном использовании

## 🛠 Технические изменения

### 1. Новый WhisperService (API)
```java
@Service
public class WhisperApiService {
    
    @Value("${openai.api.key}")
    private String apiKey;
    
    public String transcribe(File audioFile) {
        // Отправка в OpenAI Whisper API
        // Возврат транскрибации
    }
}
```

### 2. Новый OllamaService (API)
```java
@Service  
public class OpenAiFormattingService {
    
    public String formatText(String rawText) {
        // Отправка в GPT-3.5 для форматирования
        // Возврат отформатированного текста
    }
}
```

### 3. Конфигурация
```yaml
# application-lightweight.yml
openai:
  api:
    key: ${OPENAI_API_KEY}
    whisper-url: https://api.openai.com/v1/audio/transcriptions
    chat-url: https://api.openai.com/v1/chat/completions

spring:
  profiles:
    active: lightweight
```

## 🚀 Деплой на бесплатные платформы

### Railway
```dockerfile
# Dockerfile.lightweight
FROM openjdk:17-jdk-slim
COPY target/transcribator-lightweight.jar app.jar
EXPOSE 8080
CMD ["java", "-Xmx400m", "-jar", "app.jar"]
```

### Render
```yaml
# render.yaml
services:
  - type: web
    name: transcribator-bot
    env: java
    buildCommand: mvn clean package -Plightweight
    startCommand: java -Xmx400m -jar target/transcribator-lightweight.jar
```

## 📊 Сравнение версий

| Параметр | Локальная | Облегченная |
|----------|-----------|-------------|
| RAM | 8-16GB | 512MB |
| Стоимость хостинга | $100/мес | $0 |
| Стоимость API | $0 | ~$20/мес |
| Приватность | 100% | Зависит от API |
| Скорость | Быстро | Средне |
| Лимиты | Нет | Есть |

## 🎯 Рекомендация

Для начала используйте облегченную версию:
1. Бесплатный хостинг
2. Минимальные затраты на API
3. Быстрый старт
4. Можно мигрировать на локальную версию позже
