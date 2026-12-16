# llm-endpoint

Локальный [llama.cpp](https://github.com/ggml-org/llama.cpp/blob/master/tools/server/README.md) обслуживает только внутреннюю сеть Compose. Первый запуск скачивает [Qwen2.5 1.5B Instruct Q4_K_M](https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF) в `models/` и проверяет SHA-256. Веса занимают около 1,1 ГБ. По умолчанию используются до четырёх ядер CPU и 2304 МБ памяти. История и лента доступны во время загрузки модели.

## Замена модели

В `infra/.env` можно указать `MODEL_FILE=another.gguf` для файла в `infra/llm/models/` и `LLM_MODEL=another`. Для более крупной модели проверьте лимит памяти в [Compose](compose.yml).

Для уже запущенной Ollama задайте адрес сервера, доступный из контейнера анализатора, и имя установленной модели с поддержкой [структурированных ответов](https://docs.ollama.com/capabilities/structured-outputs).

```dotenv
LLM_PROTOCOL=ollama
LLM_URL=http://ollama:11434/api/chat
LLM_MODEL=qwen2.5:3b
LLM_THRESHOLD=75
```

Из `infra/` запустите `docker compose up -d --scale llm-endpoint=0`. В примере сервер `ollama` подключён к внутренней сети `news-tracker_inference`. По умолчанию у анализатора нет выхода в интернет. Для внешнего сервера явно включите дополнительную сеть командой `docker compose -f compose.yml -f llm/remote.yml up -d --scale llm-endpoint=0`. Этот вариант даёт анализатору исходящий доступ в интернет. Для OpenAI-совместимого сервера используйте `LLM_PROTOCOL=openai`, полный URL до `/v1/chat/completions` и при необходимости `LLM_API_KEY`. Удалённый сервер получит заголовки и публичные показатели отчётности. Секреты остаются вне Git.

[LanguageModel](../../news-tracker-analyzer/src/main/java/ru/newstracker/analyzer/intelligence/application/LanguageModel.java) отделяет прикладную логику от транспорта. Для другой формы JSON добавьте вариант в [ChatProtocol](../../news-tracker-analyzer/src/main/java/ru/newstracker/analyzer/intelligence/gateway/ChatProtocol.java). Для другого транспорта замените реализацию `LanguageModel`.

Запрос ограничен 95 секундами. Если модель недоступна или JSON не прошёл проверку, задание остаётся в PostgreSQL. Порог задаёт минимальный балл косвенной связи. Изменения настроек применяются к следующим разборам. У готовых оценок сохраняются модель и порог. Небольшая модель может одинаково оценивать разные компании, неверно понимать тон и пропускать связи.
