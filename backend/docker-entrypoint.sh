#!/bin/sh
set -eu

if [ "${DOCMIND_AI_MODE:-fallback}" = "ollama" ]; then
  base="${OLLAMA_BASE_URL:-http://ollama:11434}"
  echo "Waiting for the Ollama embedding model at ${base}..."
  ready=0
  i=0
  while [ "$i" -lt 180 ]; do
    if curl -fsS "${base}/api/tags" | grep -q "nomic-embed-text"; then
      ready=1
      break
    fi
    i=$((i + 1))
    sleep 2
  done
  if [ "$ready" -ne 1 ]; then
    echo "Ollama models were not visible yet. Starting anyway; the first request may fail until the pull finishes."
  fi
fi

exec java ${JAVA_OPTS:-} -jar /app/docmind.jar
