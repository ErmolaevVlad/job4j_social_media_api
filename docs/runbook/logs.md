# Runbook: Поиск и анализ логов в Grafana (Loki)

Все запросы выполняются в Grafana в разделе **Explore** (источник данных **Loki**, режим **Code**).

### 1. Поиск всех событий по конкретному HTTP-запросу (`request_id`)
Используется для трассировки одного запроса по заголовку `X-Request-Id`.

```logql
{service="social-media-api", environment="local"}
  | json
  | request_id="e3a0a2b6-02dc-4796-b88b-30c40b3da150"
```

### 2. Поиск всех ошибок сервиса (`level="ERROR"`)
Используется для быстрого выявления исключений и сбоев в работе приложения.

```logql
{service="social-media-api", environment="local", level="ERROR"}
  | json
```

### 3. История конкретной заявки в друзья (`friend_request_id`)
Позволяет увидеть все этапы жизненного цикла заявки (создание, принятие, отклонение).

```logql
{service="social-media-api", environment="local"}
  | json
  | friend_request_id="c711cb9c-86af-4681-9529-a043257d9858"
```

### 4. Фильтрация по бизнес-операции и результату (`operation` и `result`)
Помогает найти все успешные или неуспешные попытки выполнения конкретного действия.

```logql
{service="social-media-api", environment="local"}
  | json
  | operation="accept_friend_request"
  | result="success"
```

### 5. Подсчёт количества событий за последние 5 минут (метрический запрос)
Используется для оценки нагрузки и количества выполненных операций за интервал времени.

```logql
sum by (operation) (
  count_over_time({service="social-media-api", environment="local"} | json | operation != "" [5m])
)
```