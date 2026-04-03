# kv-grpc-tarantool

gRPC key-value сервис на Java поверх Tarantool 3.2.x.

## Что реализовано

- `put(key, value)` — вставка/перезапись по ключу.
- `get(key)` — получение значения по ключу.
- `delete(key)` — удаление записи по ключу.
- `range(key_since, key_to)` — server-streaming gRPC-метод, который отдает пары ключ-значение батчами.
- `count()` — количество записей в спейсе `KV`.

## Принятые допущения

- Диапазон для `range(key_since, key_to)` реализован как **half-open**: `[key_since, key_to)`.
- Порядок диапазона — лексикографический порядок первичного индекса по полю `key`.
- `null` в `value` поддержан на уровне:
  - схемы Tarantool (`is_nullable = true` для `varbinary`),
  - Java-модели (`byte[] value`, допускающий `null`),
  - gRPC API (поле `google.protobuf.BytesValue` можно не передавать, что трактуется как `null`).

## Структура проекта

```text
.
├── docker-compose.yml
├── pom.xml
├── README.md
├── tarantool
│   └── init.lua
└── src
    └── main
        ├── java
        │   └── com/example/kv
        │       ├── Main.java
        │       ├── config/AppConfig.java
        │       ├── model/KvTuple.java
        │       ├── repository/KvRepository.java
        │       ├── repository/TarantoolKvRepository.java
        │       └── service
        │           ├── KeyValueGrpcService.java
        │           └── ProtoConverters.java
        └── proto
            └── kv.proto
```

## Почему так

### 1. Хранение в `KV`

Инициализация Tarantool находится в `tarantool/init.lua`:

- создает спейс `KV`,
- задает формат:
  - `key: string`,
  - `value: varbinary, is_nullable = true`,
- создает первичный индекс по `key`,
- создает пользователя `app/app-password`,
- создает функцию `kv_count()` для `count()`.

### 2. Работа с большими диапазонами

`range()` не загружает весь диапазон в память.

Используется пагинация по первичному индексу батчами (`TARANTOOL_RANGE_BATCH_SIZE`, по умолчанию `1024`):

- первый батч — через `GE`,
- следующие батчи — через `GT` от последнего полученного ключа.

Это дает потоковую выдачу и предсказуемое потребление памяти даже на больших объемах данных.

### 3. Поддержка 5_000_000 записей

В init-скрипте для спейса выбран `vinyl`, чтобы не держать весь dataset только в RAM.

## Запуск

### Поднять Tarantool

```bash
docker compose up -d
```

### Собрать сервис

```bash
mvn clean package
```

После сборки будет создан fat jar:

```bash
java -jar target/kv-grpc-tarantool-1.0.0.jar
```

## Переменные окружения

| Переменная | По умолчанию | Описание |
|---|---:|---|
| `GRPC_PORT` | `9090` | порт gRPC сервера |
| `TARANTOOL_HOST` | `localhost` | хост Tarantool |
| `TARANTOOL_PORT` | `3301` | порт Tarantool |
| `TARANTOOL_USER` | `app` | пользователь Tarantool |
| `TARANTOOL_PASSWORD` | `app-password` | пароль Tarantool |
| `TARANTOOL_SPACE` | `KV` | имя спейса |
| `TARANTOOL_RANGE_BATCH_SIZE` | `1024` | размер батча для range |

## Семантика gRPC API

### Put

- если поле `value` отсутствует — в БД сохраняется `null`;
- если поле `value` присутствует — сохраняется набор байт.

### Get

- `found = false` — ключ не найден;
- `found = true` и `value` отсутствует — ключ найден, но в `value` хранится `null`;
- `found = true` и `value` присутствует — ключ найден, в `value` лежат байты.

### Delete

- `deleted = true` — запись была удалена;
- `deleted = false` — записи с таким ключом не было.

## Публикация в GitHub

Из этой среды я не могу сам запушить проект в публичный GitHub-репозиторий.

Чтобы выполнить это требование после скачивания проекта:

```bash
git init
git add .
git commit -m "Initial commit"
# далее push в ваш публичный репозиторий
```

Если у вас установлен GitHub CLI:

```bash
gh repo create YOUR_NAME/kv-grpc-tarantool --public --source=. --remote=origin --push
```
