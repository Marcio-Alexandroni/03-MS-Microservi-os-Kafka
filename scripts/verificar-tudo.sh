#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

./scripts/testes.sh

echo
echo "==> Subindo o sistema completo (Kafka + 4 servicos)..."
docker compose up -d --build

echo
if ./scripts/e2e.sh; then
  echo
  echo "==> VERIFICACAO COMPLETA: tudo passou."
  echo "    O sistema continua rodando. Para desligar: docker compose down"
else
  echo
  echo "==> O teste ponta a ponta falhou. Logs dos servicos:"
  docker compose logs --tail=80
  exit 1
fi
