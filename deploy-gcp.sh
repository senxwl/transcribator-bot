#!/bin/bash

# Скрипт деплоя в Google Cloud Platform

set -e

echo "🚀 Деплой Telegram Transcribator Bot в GCP"

# Проверка переменных
if [ -z "$GCP_PROJECT_ID" ]; then
    echo "❌ Установите переменную GCP_PROJECT_ID"
    echo "export GCP_PROJECT_ID=your-project-id"
    exit 1
fi

if [ -z "$GCP_ZONE" ]; then
    GCP_ZONE="us-central1-a"
    echo "ℹ️ Используется зона по умолчанию: $GCP_ZONE"
fi

INSTANCE_NAME="transcribator-bot"
MACHINE_TYPE="e2-standard-4"  # 4 vCPU, 16GB RAM
IMAGE_FAMILY="ubuntu-2004-lts"
IMAGE_PROJECT="ubuntu-os-cloud"
BOOT_DISK_SIZE="50GB"

echo "📋 Параметры деплоя:"
echo "  Проект: $GCP_PROJECT_ID"
echo "  Зона: $GCP_ZONE"
echo "  Инстанс: $INSTANCE_NAME"
echo "  Тип машины: $MACHINE_TYPE"

# Сборка JAR файла
echo "🔨 Сборка приложения..."
mvn clean package -DskipTests

# Проверка что JAR создался
if [ ! -f target/transcribator-*.jar ]; then
    echo "❌ JAR файл не найден!"
    exit 1
fi

# Создание startup script
cat > startup-script.sh << 'EOF'
#!/bin/bash

# Обновление системы
apt-get update
apt-get install -y docker.io git

# Запуск Docker
systemctl start docker
systemctl enable docker

# Клонирование репозитория (если нужно)
# git clone YOUR_REPO_URL /opt/transcribator

# Переход в директорию
cd /opt/transcribator

# Сборка Docker образа
docker build -t transcribator-bot .

# Запуск контейнера
docker run -d \
    --name transcribator-bot \
    --restart unless-stopped \
    -p 8081:8081 \
    -p 11434:11434 \
    -v /opt/transcribator/data:/app/data \
    transcribator-bot

echo "✅ Transcribator Bot запущен"
EOF

# Создание инстанса
echo "🖥️ Создание VM инстанса..."
gcloud compute instances create $INSTANCE_NAME \
    --project=$GCP_PROJECT_ID \
    --zone=$GCP_ZONE \
    --machine-type=$MACHINE_TYPE \
    --network-interface=network-tier=PREMIUM,subnet=default \
    --maintenance-policy=MIGRATE \
    --provisioning-model=STANDARD \
    --service-account=$(gcloud iam service-accounts list --format="value(email)" --filter="displayName:Compute Engine default service account") \
    --scopes=https://www.googleapis.com/auth/cloud-platform \
    --create-disk=auto-delete=yes,boot=yes,device-name=$INSTANCE_NAME,image=projects/$IMAGE_PROJECT/global/images/family/$IMAGE_FAMILY,mode=rw,size=$BOOT_DISK_SIZE,type=projects/$GCP_PROJECT_ID/zones/$GCP_ZONE/diskTypes/pd-standard \
    --metadata-from-file startup-script=startup-script.sh \
    --tags=http-server,https-server

# Создание правил firewall
echo "🔥 Настройка firewall..."
gcloud compute firewall-rules create allow-transcribator-bot \
    --project=$GCP_PROJECT_ID \
    --allow tcp:8081,tcp:11434 \
    --source-ranges 0.0.0.0/0 \
    --target-tags http-server \
    --description "Allow Transcribator Bot ports" || true

# Получение внешнего IP
echo "⏳ Ожидание создания инстанса..."
sleep 30

EXTERNAL_IP=$(gcloud compute instances describe $INSTANCE_NAME \
    --project=$GCP_PROJECT_ID \
    --zone=$GCP_ZONE \
    --format="get(networkInterfaces[0].accessConfigs[0].natIP)")

echo ""
echo "🎉 Деплой завершен!"
echo "📍 Внешний IP: $EXTERNAL_IP"
echo "🌐 URL бота: http://$EXTERNAL_IP:8081"
echo "🤖 Ollama API: http://$EXTERNAL_IP:11434"
echo ""
echo "📋 Следующие шаги:"
echo "1. Скопируйте файлы на сервер:"
echo "   gcloud compute scp --recurse . $INSTANCE_NAME:/opt/transcribator --zone=$GCP_ZONE"
echo "2. Настройте .env.production с вашими токенами"
echo "3. Перезапустите контейнер"
echo ""
echo "🔍 Мониторинг:"
echo "   gcloud compute ssh $INSTANCE_NAME --zone=$GCP_ZONE"
echo "   docker logs transcribator-bot -f"

# Очистка
rm -f startup-script.sh

echo "✅ Готово!"
