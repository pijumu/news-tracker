#!/bin/sh
set -eu
cd /models
if [ "$MODEL_FILE" = qwen.gguf ]; then
  if [ ! -s "$MODEL_FILE" ]; then
    curl -fsSL --retry 3 --connect-timeout 10 --max-time 1200 \
      https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/91cad51170dc346986eccefdc2dd33a9da36ead9/qwen2.5-1.5b-instruct-q4_k_m.gguf \
      -o "$MODEL_FILE.part"
    echo "6a1a2eb6d15622bf3c96857206351ba97e1af16c30d7a74ee38970e434e9407e  $MODEL_FILE.part" | sha256sum -c -
    mv "$MODEL_FILE.part" "$MODEL_FILE"
  fi
  echo "6a1a2eb6d15622bf3c96857206351ba97e1af16c30d7a74ee38970e434e9407e  $MODEL_FILE" | sha256sum -c -
fi
cd /app
exec /app/llama-server --host 0.0.0.0 --port 8080 -m "/models/$MODEL_FILE" \
  --alias "$MODEL_ALIAS" --threads 4 --threads-batch 4 --parallel 1 --ctx-size 3072 --no-webui
