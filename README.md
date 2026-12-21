# News Tracker

Линия цены с 2022 года для семи компаний, новости на графике и сопоставимые отчёты. Чем сильнее модель связывает публикацию с эмитентом, тем выше балл. Для метки на графике нужно фактическое движение от 5% за 120 торговых минут. Это временная связь, причинность она не доказывает.

```mermaid
flowchart LR
    RSS[RSS · HTML · Банк России · архив] --> S[news-tracker-scrapper]
    ISS[MOEX ISS] --> S
    subgraph Kafka [Kafka · 3 брокера]
        N[market.articles.v1]
        C[market.candles.v1]
        E[market.reports.v1]
        W[market.window-requests.v1]
        D[market.rejected.v1]
    end
    S --> N --> A[news-tracker-analyzer]
    S --> C --> A
    A --> W --> S
    A -->|Невалидные сообщения| D
    R[Smart-Lab · раскрытия эмитентов] --> S --> E --> A
    A <-->|Оценки и выводы| L[llm-endpoint · Qwen]
    Browser[Браузер] -->|localhost:8180| F[frontend · nftables и Nginx]
    F -->|HTTP 8080| A
    S <-->|Позиции и очередь| PG
    A <-->|Кэш цен| Cache[(Redis)]
    A <-->|JDBC primary| PG[(PostgreSQL × 3)]
    P[Patroni + etcd] --> PG
    S & A -->|Метрики| M[Prometheus]
    M --> G[Grafana]
```

- [Сборщик](news-tracker-scrapper/) читает источники, загружает цены, сам находит [отчёты МСФО](infra/reports/) и догружает пропущенное после простоя.
- [Анализатор](news-tracker-analyzer/) сохраняет данные, запрашивает у модели оценки и проверяет движение цены. Обслуживает API.
- [llm-endpoint](infra/llm/) запускает локальную Qwen через llama.cpp. Поддерживаются также Ollama и OpenAI-совместимый API.
- [Интерфейс](frontend/) показывает связь цены с событиями. Выберите Сбер и нажмите на точку за декабрь 2024 года. В карточке решения ЦБ раскройте оценки ИИ.

[Как проходят новость, свеча и отчёт](infra/flows.md) · [Этап 4. Сети и firewall](infra/firewall/) · [Когда появляется точка](infra/flows.md#новость-и-движение-цены)

## Запуск

Нужны JDK 25, Docker Engine 28+ на Linux с поддержкой nftables, Docker Compose 2.36+ и интернет для первой сборки и загрузки данных. Из корня репозитория выполните обе команды по порядку.

```sh
./gradlew build
docker compose -f infra/compose.yml up -d --build
```

Откройте [приложение](http://localhost:8180). На первом запуске дождитесь синхронизации PostgreSQL и загрузки свечей. Модель загрузит около 1,1 ГБ весов. Разбор архива идёт в фоне и на CPU может занять несколько часов. История цен и прямые упоминания доступны независимо от готовности модели. Для остановки без удаления данных выполните `docker compose -f infra/compose.yml down`.

[Сбор новостей](http://localhost:3100/d/news-scrapper) · [Реакция рынка](http://localhost:3100/d/news-analyzer) · [Интерфейс](http://localhost:3100/d/news-frontend) · [Prometheus](http://localhost:9190/targets)

[Демонстрация отказов, резервное копирование и SLO](infra/README.md) · [Схема БД](news-tracker-analyzer/src/main/resources/db/migration/)

## Разработка

Gradle Kotlin DSL, [каталог версий](gradle/libs.versions.toml) и [плагины соглашений](build-logic/) по образцу [basic-repo](https://github.com/pijumu/basic-repo). Java 25 и Spring Boot 4.0.9. Сервисы собираются независимо, общего модуля нет.

```sh
./gradlew test                     # JUnit без Spring-контекста
node frontend/test/series.test.mjs  # Node.js 22.12+
./gradlew spotlessApply            # форматирование Java
```
