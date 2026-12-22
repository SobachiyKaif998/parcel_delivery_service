# Сервис доставки посылок · LR5_student2

Вариант 14. Текущий этап — Сводка и поток статусов SSE. Исходные README.md и docs/student2.md относятся к ЛР1. Для текущей версии используйте команды ниже из каталога с pom.xml.

## Запуск

JDK 21, Maven 3.9 и Docker Compose v2. В составе запущенных контейнеров должны быть `db redis kafka`. Данные PostgreSQL сохраняются в именованном томе. Учебные реквизиты предназначены для локальной работы с вымышленными данными.

```text
docker compose config -q
docker compose up -d --wait --wait-timeout 180
mvn clean verify
java -jar target/parcel-delivery-service-0.0.1-SNAPSHOT.jar
```

В тестах по умолчанию используется изолированная база H2. Ожидается 50 тестов. При обычном запуске Flyway обновит PostgreSQL. Проверка приложения доступна по http://127.0.0.1:8080/api/parcels . Запустите текущую коллекцию целиком через Postman Runner.

| Этап | Задача | Коллекция |
|---|---|---|
| LR2_student1 | Схема PostgreSQL, посылки и маршруты | `requests/LR2_student1.postman_collection.json` |
| LR2_student2 | Транзакции доставки и история | `requests/LR2_student2.postman_collection.json` |
| LR3_student1 | Кэш посылок и маршрутов | `requests/LR3_student1.postman_collection.json` |
| LR3_student2 | Кэш доставок и отслеживания | `requests/LR3_student2.postman_collection.json` |
| LR4_student1 | Публикация регистрации и приём вручения | `requests/LR4_student1.postman_collection.json` |
| LR4_student2 | Очередь приёма и событие вручения | `requests/LR4_student2.postman_collection.json` |
| LR5_student1 | Реактивный подбор маршрута | `requests/LR5_student1.postman_collection.json` |
| LR5_student2 | Сводка и поток статусов SSE | `requests/LR5_student2.postman_collection.json` |

Остановка приложения — Ctrl+C. Для остановки контейнеров без удаления данных выполните `docker compose stop`.
