# Сервис доставки посылок

Лабораторная работа № 1, вариант 14. Модуль студента 1 отвечает за регистрацию посылок и управление маршрутами. Оформление доставки и ведение истории относятся к модулю студента 2.

## Запуск в VS Code

Откройте через **File → Open Folder** папку с `pom.xml`. В меню **Terminal → New Terminal** выполните команды по очереди.

```bash
java -version
./mvnw clean test
./mvnw spring-boot:run
```

Нужен JDK 21. Maven Wrapper скачает Maven и зависимости при первом запуске. Для Windows PowerShell используйте `.\mvnw.cmd` вместо `./mvnw`. На macOS и Linux при ошибке `Permission denied` выполните `chmod +x mvnw`.

Дождитесь `Started ParcelDeliveryApplication`. Откройте [список посылок](http://localhost:8080/api/parcels) или [список маршрутов](http://localhost:8080/api/routes). Пустой массив `[]` означает, что сервер работает и записей пока нет. Остановка сервера — **Ctrl+C**. Данные хранятся в памяти и сбрасываются после остановки. Docker и база данных для этой версии не нужны.

Для запуска готового JAR выполните `./mvnw clean package` и затем `java -jar target/parcel-delivery-service-0.0.1-SNAPSHOT.jar`.

## Демонстрация

* В VS Code установите расширение **REST Client** (Huachao Mao). Откройте [student1.http](requests/student1.http) и нажимайте **Send Request** над запросами по порядку. Запросы 1 и 9 запоминают ID созданных объектов. После перезапуска сервера повторите их.
* В Postman импортируйте [коллекцию](requests/student1.postman_collection.json) и запустите её через **Run collection**. Все 19 запросов используют переменную `baseUrl` со значением `http://localhost:8080`. В конце остаются активный маршрут и зарегистрированная посылка для проверки второго модуля.
* Без расширений откройте второй терминал и выполните следующий пример. В первом терминале должен работать сервер.

```bash
curl -i http://localhost:8080/api/routes -H 'Content-Type: application/json' \
  -d '{"name":"Москва — Казань","originCity":"Москва","destinationCity":"Казань","description":"Наземная доставка","estimatedDays":3,"maxWeight":20}'
curl http://localhost:8080/api/routes
```

## REST API

| Метод | Путь | Результат |
| --- | --- | --- |
| POST | `/api/parcels` | 201, новая посылка с трек-номером и статусом REGISTERED |
| GET | `/api/parcels` | 200, список с фильтрами status, senderCity, recipientCity |
| GET | `/api/parcels/{id}` | 200, посылка |
| PUT | `/api/parcels/{id}` | 200, полное обновление данных зарегистрированной посылки |
| DELETE | `/api/parcels/{id}` | 204, удаление зарегистрированной посылки |
| POST | `/api/routes` | 201, новый активный маршрут |
| GET | `/api/routes` | 200, список с фильтрами originCity, destinationCity, active |
| GET | `/api/routes/{id}` | 200, маршрут |
| PUT | `/api/routes/{id}` | 200, полное обновление с обязательным полем active |

Вес указывается в килограммах, размеры в сантиметрах, срок в днях. Все эти значения положительные. Телефон содержит от 7 до 15 цифр и может начинаться с плюса. Сервер назначает ID, трек-номер, время регистрации и статус. При создании он возвращает путь к объекту в заголовке `Location`.

Для маршрута нужны разные города. Менять направление после создания нельзя, так как на маршрут могут ссылаться доставки. Вместо удаления маршрут можно отключить через PUT с `active: false`.

Ошибки обрабатывает `GlobalExceptionHandler` с аннотацией `@RestControllerAdvice`. В JSON есть поля `timestamp`, `status`, `error`, `message`, `path`, `fieldErrors`. Отрицательный вес даёт 400, неизвестная посылка — 404, совпадающие города маршрута — 409.

## Устройство приложения и интеграция

Точка входа — `com.example.parceldelivery.ParcelDeliveryApplication`. Контроллеры принимают DTO с проверкой `@Valid`, сервисы применяют бизнес-правила, репозитории сохраняют неизменяемые объекты в памяти. В ЛР2 реализации из `repository.memory` можно заменить хранилищем PostgreSQL.

Второй модуль добавляется в то же приложение. Для доступа к посылкам и маршрутам внедрите через конструктор сервисы из пакета `service` и общий компонент `config.BusinessOperationLock`.

| Метод | Результат |
| --- | --- |
| `ParcelService.getById(Long id)` | ParcelResponse |
| `ParcelService.getByTrackingNumber(String trackingNumber)` | ParcelResponse |
| `ParcelService.updateStatus(Long id, ParcelStatus expected, ParcelStatus next)` | ParcelResponse после проверки текущего статуса и перехода |
| `DeliveryRouteService.getById(Long id)` | RouteResponse |
| `BusinessOperationLock.execute(Supplier<T> operation)` | Результат операции под общей блокировкой |

Допустимая цепочка — `REGISTERED → ACCEPTED → IN_TRANSIT → OUT_FOR_DELIVERY → DELIVERED`. Отмена возможна только из `ACCEPTED` в `CANCELLED`. Из обоих конечных состояний переходов нет. Публичного метода HTTP для прямого изменения статуса посылки нет.

При оформлении доставки модуль студента 2 должен поместить проверку посылки, активности маршрута, направления, лимита веса и согласованные изменения в один вызов `lock.execute(...)`. Блокировка предотвращает конкурирующие изменения внутри одного процесса. Отката при ошибке нет, поэтому выполняйте проверки до записи.

## Проверка

`ParcelModuleTest` содержит 7 тестов правил работы с данными, `ParcelApiTest` — 5 тестов Spring Boot и MockMvc. Для проверки выполните `./mvnw clean test`. Ожидается 12 выполненных тестов без ошибок и пропусков.
