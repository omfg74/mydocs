# Docs

Self-hosted хранилище фото и сканов документов: паспорт, диплом и другие файлы с подписью. Метаданные хранятся в PostgreSQL, файлы — в приватном S3-хранилище Silo. Веб-интерфейс встроен в приложение и подходит для iPhone. Android-приложение умеет синхронизировать список, кешировать файлы офлайн и отправлять их через системный шаринг.

Это личное хранилище, не сертифицированный архив. Паспортные данные чувствительны: держите сервер за HTTPS, сильными паролями и закрытой сетью.

Требования, контракт API и критерии приёмки описаны в [SDD-спецификации MVP](specs/001-document-vault/spec.md).

## Что входит в стек

- Spring Boot API + адаптивный React-интерфейс в одном контейнере
- PostgreSQL 16
- Silo (форк MinIO) как S3-совместимое хранилище (порт наружу не публикуется)
- Нативное Android-приложение на Kotlin / Jetpack Compose

## Требования

- Docker и Docker Compose plugin
- Для разработки бэкенда: JDK 21
- Для веб-разработки: Node.js 22
- Для Android: Android Studio, Android SDK, JDK 17

## Быстрый запуск

```bash
cp .env.example .env
# отредактируйте пароли в .env
docker compose up --build
```

Откройте http://localhost:8080, зарегистрируйтесь email и паролем (минимум 12 символов) и загрузите документ. Первый аккаунт создаётся свободно; после этого регистрация закрыта, пока в `.env` не включён `DOCS_REGISTRATION_ENABLED=true`.

Если сборка падает на `npm install` / `ETIMEDOUT`, в `.env` укажите зеркало npm и пересоберите:

```bash
NPM_REGISTRY=https://registry.npmmirror.com
docker compose up --build -d
```

Остановка:

```bash
docker compose down
```

Данные PostgreSQL и MinIO остаются в Docker volumes `pgdata` и `miniodata`.

## Переменные окружения

Файл `.env` читает Compose. Шаблон — `.env.example`.

| Переменная | Назначение |
|---|---|
| `POSTGRES_PASSWORD` | Пароль пользователя `docs` в PostgreSQL |
| `MINIO_ROOT_USER` | Логин MinIO / ключ доступа S3 |
| `MINIO_ROOT_PASSWORD` | Пароль MinIO / секрет S3 |
| `MINIO_BUCKET` | Имя приватного bucket, по умолчанию `docs` |
| `APP_PORT` | Порт на хосте, по умолчанию `8080` |
| `SESSION_COOKIE_SECURE` | `true`, если приложение доступно по HTTPS |
| `SERVER_FORWARD_HEADERS_STRATEGY` | `framework`, если перед приложением reverse proxy передаёт `X-Forwarded-*`; иначе `none` |
| `DOCS_REGISTRATION_ENABLED` | `true`, чтобы разрешить регистрацию после первого аккаунта |
| `APP_BIND` | Адрес публикации порта, по умолчанию `0.0.0.0` |
| `NPM_REGISTRY` | Реестр npm для сборки образа, по умолчанию `https://registry.npmjs.org` |

Внутри контейнера приложения также используются:

- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`
- `DOCS_STORAGE_ENDPOINT`, `DOCS_STORAGE_ACCESS_KEY`, `DOCS_STORAGE_SECRET_KEY`, `DOCS_STORAGE_BUCKET`
- `DOCS_UPLOAD_MAX_FILE_SIZE` / `DOCS_UPLOAD_MAX_REQUEST_SIZE` (лимиты multipart)
- `DOCS_UPLOAD_MAX_FILE_BYTES` — максимум одного файла, по умолчанию 20 МБ
- `DOCS_UPLOAD_MAX_FILES` — максимум файлов в одном документе, по умолчанию 20

MinIO не публикуется на хост. Клиенты никогда не получают прямые S3 URL: скачивание идёт только через API после проверки сессии и владельца.

## Первый вход

1. Откройте веб-интерфейс.
2. Создайте аккаунт. Первый пользователь регистрируется свободно; следующие аккаунты — только если включён `DOCS_REGISTRATION_ENABLED`.
3. Нажмите «Добавить», укажите название (например, «Паспорт») и прикрепите одно или несколько JPEG/PNG/WebP/PDF.
4. Откройте документ, чтобы посмотреть или скачать файлы.

## HTTPS и публикация в интернет

Перед доступом извне поставьте reverse proxy (Caddy, nginx, Traefik) с TLS и проксируйте на `APP_PORT`.

Рекомендации:

- В `.env` поставьте `SESSION_COOKIE_SECURE=true`.
- Поставьте `SERVER_FORWARD_HEADERS_STRATEGY=framework` только если перед приложением стоит reverse proxy.
- Не открывайте порты PostgreSQL и MinIO.
- Ограничьте доступ firewall / VPN, если сервер не только ваш.
- Смените пароли из `.env.example`.
- Сразу создайте первый аккаунт: пока пользователей нет, регистрация открыта.

По умолчанию приложение не доверяет `X-Forwarded-*`. Эти заголовки учитываются только при `SERVER_FORWARD_HEADERS_STRATEGY=framework`.

## Android

1. Откройте каталог `android/` в Android Studio.
2. Создайте `android/local.properties` со строкой `sdk.dir=...` (Android Studio сделает это сама).
3. Адрес сервера задаётся в приложении: на экране входа нажмите «Адрес сервера» или откройте настройки из списка документов. Примеры: `http://10.0.2.2:8080` для эмулятора, `http://192.168.1.20:8080` для телефона в той же Wi‑Fi сети, `https://docs.example.com` для продакшена.

   Значение по умолчанию при первой установке берётся из `android/gradle.properties`:

```
docs.baseUrl=http://10.0.2.2:8080
```

4. Соберите и установите модуль `app`.

Возможности приложения:

- регистрация и вход с той же session cookie, что и веб
- список и поиск документов
- загрузка нескольких фото/PDF
- просмотр, удаление и системный шаринг (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)
- локальный кеш Room + файлы в приватной директории приложения
- список показывается из кеша сразу, затем обновляется с сервера
- файлы скачиваются при открытии; pull-to-refresh синхронизирует метаданные и удаляет локальные копии документов, которых больше нет на сервере

Офлайн-очередь новых загрузок в MVP нет: без сети можно смотреть уже скачанные файлы.

## Разработка без Docker-образа приложения

Поднимите только зависимости и пробросьте их на localhost:

```bash
docker compose -f compose.yml -f compose.dev.yml up postgres minio
```

Бэкенд:

```bash
./gradlew bootRun
```

По умолчанию API ждёт PostgreSQL на `localhost:5432` (user/password `docs`/`docs`) и MinIO на `localhost:9000`. Для локального MinIO временно опубликуйте порт 9000 или задайте `DOCS_STORAGE_ENDPOINT`.

Веб с hot reload:

```bash
cd web
npm install
npm run dev
```

Vite проксирует `/api` на `http://localhost:8080`.

## Обновление

```bash
git pull
docker compose up --build -d
```

Миграции Flyway применяются при старте API. Перед мажорным обновлением сделайте backup.

## Backup и restore

PostgreSQL:

```bash
docker compose exec postgres pg_dump -U docs docs > docs.sql
docker compose exec -T postgres psql -U docs docs < docs.sql
```

MinIO (том `miniodata`):

```bash
docker run --rm -v docs_miniodata:/data -v "$PWD":/backup alpine tar czf /backup/minio.tar.gz /data
docker run --rm -v docs_miniodata:/data -v "$PWD":/backup alpine tar xzf /backup/minio.tar.gz -C /
```

Имя volume может отличаться (`<каталог>_miniodata`). Проверьте через `docker volume ls`.

Храните дампы так же бережно, как сами документы.

## API

Базовый путь: `/api/v1`. Сессия — cookie `DOCSSESSION`. Изменяющие запросы требуют CSRF: сначала `GET /api/v1/auth/csrf`, затем заголовок `X-XSRF-TOKEN` из cookie `XSRF-TOKEN`.

| Метод | Путь | Описание |
|---|---|---|
| GET | `/api/v1/auth/csrf` | Выдаёт CSRF cookie |
| GET | `/api/v1/auth/registration` | `{open}` — можно ли создать аккаунт |
| POST | `/api/v1/auth/register` | Регистрация `{email,password}` |
| POST | `/api/v1/auth/login` | Вход |
| POST | `/api/v1/auth/logout` | Выход |
| GET | `/api/v1/auth/me` | Текущий пользователь |
| GET | `/api/v1/documents?q=&page=&size=` | Список и поиск по названию |
| POST | `/api/v1/documents` | multipart: `title`, `files` |
| GET | `/api/v1/documents/{id}` | Метаданные документа |
| GET | `/api/v1/documents/{id}/files/{fileId}` | Содержимое файла |
| DELETE | `/api/v1/documents/{id}` | Удаление документа и файлов |

Ошибки: `{ "code": "...", "message": "..." }`.

Допустимые типы файлов определяются по сигнатуре, не по расширению: JPEG, PNG, WebP, PDF.

## Тесты

```bash
./gradlew test
cd web && npm test
cd android && ./gradlew test
```

Интеграционные тесты бэкенда поднимают PostgreSQL и Silo через Testcontainers (нужен Docker).

## Ограничения MVP

- Нет восстановления пароля, подтверждения email и 2FA
- Нет папок, тегов, OCR и версий
- Нет шаринга ссылкой между пользователями
- Нет очереди офлайн-загрузок на Android
- После первого аккаунта регистрация закрыта; для внешнего доступа всё равно нужен HTTPS и сильный пароль
