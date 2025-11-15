# 🚀 Руководство по деплою в Google Cloud Platform

## 📋 Подготовка

### 1. Регистрация в GCP
1. Перейдите на [cloud.google.com](https://cloud.google.com)
2. Зарегистрируйтесь (нужна банковская карта для верификации)
3. Получите $300 бесплатных кредитов на 90 дней
4. Создайте новый проект

### 2. Установка Google Cloud CLI
```bash
# На macOS
brew install google-cloud-sdk

# Авторизация
gcloud auth login
gcloud config set project YOUR_PROJECT_ID
```

### 3. Включение API
```bash
# Включите необходимые API
gcloud services enable compute.googleapis.com
gcloud services enable container.googleapis.com
```

## 🔧 Настройка проекта

### 1. Обновите токены
Отредактируйте файл `.env.production`:
```bash
# Замените на ваши реальные значения
TELEGRAM_BOT_TOKEN=8085414160:AAGcV_Ue8cMhkmeq_xhVO8BjVvtMay-pwCM
TELEGRAM_BOT_USERNAME=SosambaJava_bot
```

### 2. Сборка проекта
```bash
# Убедитесь что проект собирается
mvn clean package -DskipTests
```

## 🚀 Деплой

### Автоматический деплой
```bash
# Установите переменные
export GCP_PROJECT_ID="your-project-id"
export GCP_ZONE="us-central1-a"

# Запустите деплой
chmod +x deploy-gcp.sh
./deploy-gcp.sh
```

### Ручной деплой (если автоматический не работает)

#### 1. Создание VM
```bash
gcloud compute instances create transcribator-bot \
    --machine-type=e2-standard-4 \
    --zone=us-central1-a \
    --image-family=ubuntu-2004-lts \
    --image-project=ubuntu-os-cloud \
    --boot-disk-size=50GB \
    --tags=http-server
```

#### 2. Настройка Firewall
```bash
gcloud compute firewall-rules create allow-transcribator \
    --allow tcp:8081,tcp:11434 \
    --source-ranges 0.0.0.0/0 \
    --target-tags http-server
```

#### 3. Подключение к VM
```bash
gcloud compute ssh transcribator-bot --zone=us-central1-a
```

#### 4. Установка на сервере
```bash
# Обновление системы
sudo apt update && sudo apt upgrade -y

# Установка Docker
sudo apt install -y docker.io
sudo systemctl start docker
sudo systemctl enable docker
sudo usermod -aG docker $USER

# Перезайдите в SSH после добавления в группу docker
exit
gcloud compute ssh transcribator-bot --zone=us-central1-a
```

#### 5. Копирование файлов
```bash
# На локальной машине
gcloud compute scp --recurse . transcribator-bot:/home/$USER/transcribator --zone=us-central1-a
```

#### 6. Запуск на сервере
```bash
# На сервере
cd transcribator

# Сборка Docker образа
docker build -t transcribator-bot .

# Запуск контейнера
docker run -d \
    --name transcribator-bot \
    --restart unless-stopped \
    -p 8081:8081 \
    -p 11434:11434 \
    transcribator-bot
```

## 📊 Мониторинг

### Проверка статуса
```bash
# Подключение к серверу
gcloud compute ssh transcribator-bot --zone=us-central1-a

# Проверка контейнера
docker ps
docker logs transcribator-bot -f

# Проверка ресурсов
htop
df -h
```

### Получение IP адреса
```bash
gcloud compute instances describe transcribator-bot \
    --zone=us-central1-a \
    --format="get(networkInterfaces[0].accessConfigs[0].natIP)"
```

## 💰 Управление расходами

### Примерная стоимость
- **e2-standard-4**: ~$100/месяц
- **Диск 50GB**: ~$2/месяц
- **Трафик**: ~$1-5/месяц

### Экономия
```bash
# Остановка инстанса (сохраняет диск)
gcloud compute instances stop transcribator-bot --zone=us-central1-a

# Запуск инстанса
gcloud compute instances start transcribator-bot --zone=us-central1-a

# Удаление инстанса (удаляет все!)
gcloud compute instances delete transcribator-bot --zone=us-central1-a
```

## 🔧 Обновление бота

### 1. Локальные изменения
```bash
# Внесите изменения в код
# Пересоберите проект
mvn clean package -DskipTests
```

### 2. Обновление на сервере
```bash
# Копирование новых файлов
gcloud compute scp target/transcribator-*.jar transcribator-bot:/home/$USER/transcribator/target/ --zone=us-central1-a

# На сервере
docker stop transcribator-bot
docker rm transcribator-bot
docker build -t transcribator-bot .
docker run -d --name transcribator-bot --restart unless-stopped -p 8081:8081 -p 11434:11434 transcribator-bot
```

## 🆘 Устранение проблем

### Проблемы с памятью
```bash
# Увеличьте swap
sudo fallocate -l 4G /swapfile
sudo chmod 600 /swapfile
sudo mkswap /swapfile
sudo swapon /swapfile
```

### Проблемы с Docker
```bash
# Очистка Docker
docker system prune -a

# Перезапуск Docker
sudo systemctl restart docker
```

### Проблемы с моделями
```bash
# Проверка места на диске
df -h

# Ручное скачивание модели Whisper
wget -O models/ggml-base.bin https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.bin

# Проверка Ollama
docker exec -it transcribator-bot ollama list
```

## ✅ Готово!

После успешного деплоя ваш бот будет доступен 24/7 в облаке Google!

**Время работы на $300 кредитах**: ~2-3 месяца

**Следующий шаг**: Настройте мониторинг и бэкапы для продакшн использования.
