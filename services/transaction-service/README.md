# transaction-service

Production-grade финтех-микросервис для конвейера обнаружения мошенничества в реальном времени.  
Сервис принимает финансовые транзакции по JSON-RPC, обеспечивает идемпотентность и защиту баланса через advisory lock в PostgreSQL и публикует события в Kafka через transactional outbox.

## Технологический стек

- Java 25
- Spring Boot 3
- Gradle
- PostgreSQL
- Apache Kafka
- Flyway
- Docker
- Kubernetes-ready манифесты

## Архитектура

Используется Clean / Hexagonal архитектура с четкими границами:

- `controller` - транспортный слой JSON-RPC (`POST /rpc`)
- `application` - use cases, оркестрация, метрики
- `domain` - бизнес-модель (`Account`, `Transaction`, `Money`)
- `repository` - адаптеры персистентности (JPA + Spring Data)
- `infrastructure` - Kafka producer, адаптер advisory lock
- `outbox` - фоновый воркер публикации outbox-событий
- `config` - Spring-конфигурация
- `exception` - централизованная обработка ошибок JSON-RPC

### Поток создания транзакции

1. Валидация запроса
2. Проверка idempotency key
3. Захват PostgreSQL advisory lock для аккаунта
4. Загрузка аккаунта и проверка статуса
5. Проверка доступного баланса
6. Сохранение транзакции
7. Сохранение outbox-события в той же транзакции БД
8. Commit

## Схема базы данных

Flyway-миграция: `src/main/resources/db/migration/V1__init_schema.sql`

Таблицы:

- `users`
- `accounts`
- `transactions`
- `outbox_events`

Индексы:

- `transactions(idempotency_key)` - уникальный поиск по идемпотентности
- `transactions(account_id, created_at)` - выборка списка транзакций
- `outbox_events(status, created_at)` - polling для outbox-воркера

## JSON-RPC API

Endpoint: `POST /rpc`

Поддерживаемые методы:

- `createTransaction`
- `getTransaction`
- `listTransactions`
- `cancelTransaction`

### Запрос `createTransaction`

```json
{
  "jsonrpc": "2.0",
  "method": "createTransaction",
  "params": {
    "accountId": "f1b8b744-cb7f-4d9f-9df2-b778bcfc2c6f",
    "amount": 1500,
    "currency": "EUR",
    "merchantId": "amazon",
    "idempotencyKey": "f8f0365b-9348-4b9b-84f5-7f3efdc04628"
  },
  "id": 1
}
```

### Успешный ответ

```json
{
  "jsonrpc": "2.0",
  "result": {
    "id": "6a1c1202-24ba-49af-aaf2-d4f2e3a4532d",
    "accountId": "f1b8b744-cb7f-4d9f-9df2-b778bcfc2c6f",
    "amount": 1500.00,
    "currency": "EUR",
    "merchantId": "amazon",
    "status": "APPROVED",
    "idempotencyKey": "f8f0365b-9348-4b9b-84f5-7f3efdc04628",
    "createdAt": "2026-03-15T10:00:00Z"
  },
  "id": 1
}
```

### Ответ с ошибкой

```json
{
  "jsonrpc": "2.0",
  "error": {
    "code": -32001,
    "message": "INSUFFICIENT_FUNDS"
  },
  "id": 1
}
```

Коды ошибок:

- `-32001` `INSUFFICIENT_FUNDS`
- `-32002` `ACCOUNT_BLOCKED`
- `-32003` `INVALID_REQUEST`

## Outbox Pattern

При создании транзакции:

- вставка записи в `transactions`
- вставка записи в `outbox_events` со статусом `NEW`

Алгоритм outbox-воркера (`OutboxWorker`):

```sql
SELECT *
FROM outbox_events
WHERE status='NEW'
ORDER BY created_at
LIMIT 100
FOR UPDATE SKIP LOCKED;
```

Воркер публикует в Kafka topic: `transactions.raw`, затем помечает события как `SENT`.

## Наблюдаемость

Метрики Prometheus доступны на `/actuator/prometheus`:

- `transactions_created_total`
- `transactions_failed_total`
- `transaction_latency`

## Локальный запуск

### 1) Поднять зависимости

```bash
docker compose up -d postgres kafka
```

### 2) Запустить сервис

```bash
./gradlew bootRun
```

URL сервиса: `http://localhost:8080/rpc`

### 3) Запустить тесты

```bash
./gradlew test
```

Интеграционные тесты репозиториев используют Testcontainers PostgreSQL.

## Docker

Сборка образа:

```bash
docker build -t transaction-service:local .
```

Запуск с локальной инфраструктурой:

```bash
docker compose up --build
```

## Kubernetes

Пример манифеста:

- `k8s/transaction-service.yaml`

Содержит:

- `ConfigMap`
- `Deployment`
- `Service`

Применение:

```bash
kubectl apply -f k8s/transaction-service.yaml
```

> Для deployment ожидается secret `transaction-service-secrets` с ключами `db-username` и `db-password`.
