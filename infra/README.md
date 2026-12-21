# Локальный стенд

[Запуск из корня](../README.md). Ниже все команды, кроме копирования, выполняются из `infra/`. Для именованных интерфейсов нужен Docker Engine 28+ на Linux с поддержкой nftables и Docker Compose 2.36+. Порты открыты на localhost. Пароли в конфигурации предназначены только для локального стенда. [Путь новости, свечи и отчёта](flows.md).

## Быстрый показ

1. Проверьте `docker compose ps` и [hello](http://localhost:8180/api/hello). В [интерфейсе](http://localhost:8180) выберите «Газпром», нажмите «Все» и откройте метку. В финансах наведите на точку, откройте отчёт.
2. Переключите «Все» и «Важные». Раскройте оценки ИИ и перейдите от новости к графику. Добавьте и удалите закладку. Это `INSERT` и `DELETE` в `bookmarks`, чтение списка — `SELECT`, расчёт реакции — `UPDATE articles`.
3. Покажите TTL кэша, статусы и роли узлов. Любая работающая нода PostgreSQL подходит для чтения. На первом запуске дождитесь `Sync Standby` в состоянии `streaming`.

```sh
curl -fsS localhost:8180/api/companies/SBER/candles -o /dev/null
docker compose exec redis redis-cli TTL candles:SBER
docker compose exec db1 psql -d tracker -c 'SELECT status, count(*) FROM articles GROUP BY status'
docker compose exec db1 patronictl -c /etc/patroni.yml list
```

[Prometheus](http://localhost:9190/targets) опрашивает два Java-сервиса раз в 10 секунд. Grafana автоматически загружает панели [сборщика](http://localhost:3100/d/news-scrapper), [анализатора](http://localhost:3100/d/news-analyzer) и [запросов интерфейса](http://localhost:3100/d/news-frontend). Запросы интерфейса измеряются на стороне API, включая автообновления. Состояние очереди и объём истории берутся из БД. Счётчики и перцентили считаются с запуска процесса. Пока событие не произошло, соответствующий график может быть пустым.

## Этап 4. Сети и firewall

[Сегменты и правила](firewall/). На работающем стенде `./firewall/demo.sh --check` проверяет изоляцию и ограничения Nginx без отключения API. Вариант `./firewall/demo.sh` дополнительно блокирует связь с анализатором на несколько секунд. Ответ API меняется с 200 на 502 и обратно на 200. Статика остаётся доступной.

## Этап 5. Отказ PostgreSQL

Из вывода `patronictl list` возьмите имя с ролью `Leader`. В примере это `db1`. Если лидер другой, замените имя в `stop` и `start`, для просмотра выберите оставшийся узел. Останавливайте один узел за раз.

```sh
docker compose stop -t 0 db1
docker compose exec db2 patronictl -c /etc/patroni.yml list
curl -fsS 'localhost:8180/api/companies/SBER/news?filter=ALL'
docker compose exec db2 patronictl -c /etc/patroni.yml list
docker compose start db1
```

Сразу после остановки сохраните новость в UI. Дождитесь ответа и откройте «Сохранённые». В списке Patroni изменятся лидер и номер временной линии TL. После возврата старого лидера проверьте `streaming` и нулевое отставание. При повторной проверке на локальном стенде 16 декабря 2026 года после остановки db1 лидером стал db2. Запрос записи вернул HTTP 204 через 20,8 с. После возврата db1 обе реплики имели нулевое отставание.

[Patroni](https://patroni.readthedocs.io/en/latest/replication_modes.html) использует etcd и строгий синхронный режим. Из трёх узлов один подтверждает запись вместе с лидером, третий может стать синхронным после отказа. Клиенту [pgJDBC](https://jdbc.postgresql.org/documentation/use/) передаются три адреса и `targetServerType=primary`. Поиск лидера занимает время. При отсутствии обеих реплик запись будет ждать подтверждения.

## Этап 5. Отказ Kafka

```sh
docker compose exec kafka1 /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka1:9092 --describe --topic market.articles.v1
docker compose stop -t 0 kafka3
docker compose exec kafka1 /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka1:9092 --describe --topic market.articles.v1
```

Дождитесь, пока у всех шести разделов появятся лидеры и в ISR останутся два брокера. Повторите доставку уже существующей архивной записи с тем же UUID. Команда ниже рассчитана на включённый архив.

```sh
echo '{"id":"9751032d-0b7b-3d59-a53b-4b85db329991","ticker":"SBER","source":"Интерфакс · архив","title":"США объявили об ограничениях для Сбербанка и ещё трёх российских банков","url":"https://www.interfax.ru/business/824351","publishedAt":"2022-02-24T19:46:00Z"}' |
  docker compose exec -T kafka1 /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server kafka1:9092 --topic market.articles.v1 --command-property acks=all --sync
docker compose exec kafka1 /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server kafka1:9092 --describe --group impact-v1
docker compose exec db1 psql -d tracker -c "SELECT count(*) FROM articles WHERE id='9751032d-0b7b-3d59-a53b-4b85db329991'"
docker compose start kafka3
```

В группе потребителей отставание активных разделов возвращается к нулю, в БД остаётся одна строка. После старта снова выполните `--describe` и проверьте три ISR. При `acks=all` и `min.insync.replicas=2` запись переживает потерю одного брокера. Потребитель подтверждает смещение после сохранения в БД.

Отдельно проверена доставка минутных свечей с остановленным kafka3. Воспроизвести её можно во время той же остановки, до `docker compose start kafka3`. Понадобится уже рассчитанное событие по GAZP с включённым архивом.

```sh
echo '{"articleId":"21ce8a4e-ef35-3336-a86e-56cf3525721c","ticker":"GAZP","publishedAt":"2022-06-30T07:56:00Z"}' |
  docker compose exec -T kafka1 /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server kafka1:9092 --topic market.window-requests.v1 --command-property acks=all --sync
docker compose exec kafka1 /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server kafka1:9092 --describe --group market-history-v1 --group candle-windows-v1
```

Контрольный результат — нулевое отставание по шести разделам обоих топиков. Запись GAZP остаётся в статусе `SIGNAL`, изменение −13,047259%. После возврата брокера команда `docker compose exec kafka1 /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka1:9092 --describe --under-replicated-partitions` не должна выводить разделы.

## Копия и восстановление

Из корня репозитория выполните обе команды. Скрипт находит primary, делает логическую копию через `pg_dump -Fc`, проверяет оглавление и восстанавливает в **новую базу**. Рабочая `tracker` остаётся доступной.

```sh
copy=$(infra/snapshot.sh backup)
infra/snapshot.sh restore "$copy"
```

Сравните число строк в восстановленной базе с `tracker`. Имя копии данных начинается с `restore_`. Для перевода API на неё измените имя базы в `SPRING_DATASOURCE_URL` обоих приложений, сохранив параметры поиска primary, и пересоздайте их. При возврате к старому снимку учтите смещения Kafka и TTL кэша. В дампе только PostgreSQL.

## Цели надёжности

| Показатель | Цель и обоснование |
| --- | --- |
| SLO доступности API | 99,9% успешных ответов за 30 дней при работающем хосте. Считать по `http_server_requests_seconds_count` для `/api/.*`, исключив 4xx. Подходит для наблюдения с задержкой котировок. |
| MTTR одного узла | До 45 с в среднем до возобновления записи. В бюджет входят TTL лидера 15 с, выборы, назначение реплики и повторы. Замерять от остановки до успешной записи. |
| MTBF | Цель от 24 ч между отказами сервиса на работающем стенде. При MTTR 45 с расчётная доступность около 99,95%. Для измерения нужен журнал инцидентов за длительный период. |
| RPO / RTO | При потере одного узла цель — 0 потерянных подтверждённых транзакций. Для потери всего кластера цель — до суток данных и до 15 минут на восстановление небольшой базы при наличии готового стенда. Это предполагает ежедневный дамп вне хоста. Скрипт запускается вручную. |

Таймаут подключения к БД — 2 с на узел, чтения — 8 с, ожидания пула — 4 с. Для запросов API доступно пять повторов с паузой 1 с. Клиенты RSS и MOEX повторяют ошибки ввода-вывода дважды. При недоступном Redis чтение идёт в БД, от повторных вставок защищает уникальный ключ.

Все контейнеры и тома находятся на одном компьютере. Один etcd, Redis, nginx и по одному экземпляру приложений ограничивают доступность стенда. Цели выше не являются измеренной статистикой или гарантией при аварии хоста.

## Контракты и инженерные решения

Все топики имеют шесть разделов, три копии, минимум две синхронные реплики. Отправитель ждёт подтверждения всех синхронных реплик. JSON передаётся строкой. Время публикации и снимка передаётся с зоной, начало свечи — по Москве.

| Топик | Ключ | Содержание |
| --- | --- | --- |
| `market.articles.v1` | тикер или UUID | UUID, необязательный эмитент, источник, заголовок, ссылка и время публикации |
| `market.window-requests.v1` | UUID статьи | Эмитент, время публикации, срок действия запроса |
| `market.candles.v1` | тикер | Дневной или десятиминутный ряд либо минутный пакет с UUID статьи |
| `market.reports.v1` | тикер, период и год | Показатель в млрд ₽ и ссылка на источник |
| `market.rejected.v1` | исходный ключ | Сообщения, которые анализатор не смог обработать из-за формата или нарушения ограничений |

- [Разделение слоёв](https://martinfowler.com/bliki/PresentationDomainDataLayering.html) применяется внутри функциональных пакетов. Границы и циклы проверяет [ArchUnit](https://www.archunit.org/userguide/html/000_Index.html).
- [Подтверждения Kafka](https://kafka.apache.org/41/configuration/producer-configs/) и очередь в PostgreSQL защищают публикацию. [Идемпотентный потребитель](https://microservices.io/patterns/communication-style/idempotent-consumer.html) обрабатывает повторы. [Spring Kafka](https://docs.spring.io/spring-kafka/reference/kafka/annotation-error-handling.html) повторяет запрос при временном отказе БД.
- [Сравнимые промежуточные периоды](https://www.ifrs.org/issued-standards/list-of-standards/ias-34-interim-financial-reporting/) отображаются отдельным рядом. [Метки на графике](https://tradingview.github.io/lightweight-charts/examples/markers-and-lines/) связывают график цены с лентой.
- [Рекомендации Prometheus](https://prometheus.io/docs/practices/instrumentation/) помогают отделить накопительные счётчики от состояния в БД. Метки ограничены эмитентами, источниками, статусами и категориями.

## Восстановление сбора

Для проверки можно остановить `docker compose stop scrapper`, затем запустить `docker compose start scrapper`. Убедитесь, что меняются даты подтверждения и уменьшается очередь. Для архивного обхода нужен простой более десяти минут либо разрыв в RSS.

```sh
docker compose exec db1 psql -d tracker -c 'SELECT * FROM scrapper.candle_cursor'
docker compose exec db1 psql -d tracker -c 'SELECT * FROM scrapper.feed_cursor'
docker compose exec db1 psql -d tracker -c 'SELECT * FROM scrapper.feed_gaps'
docker compose exec db1 psql -d tracker -c 'SELECT quarantined,count(*) FROM scrapper.news_outbox WHERE published_at IS NULL GROUP BY quarantined'
docker compose exec db1 psql -d tracker -c 'SELECT count(scores) AS reviewed,count(*) AS total FROM stories'
```

[Выбор модели](llm/) · [Поиск отчётов](reports/) · [Состояние задания и перезапуск](https://docs.spring.io/spring-batch/docs/current/api/org/springframework/batch/item/ItemStream.html)
