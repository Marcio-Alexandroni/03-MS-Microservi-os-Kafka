#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

echo "==> Rodando 'mvn verify' nos 4 servicos (Java 17, dentro do Docker)..."
docker run --rm \
  -v "$PWD":/workspace \
  -v sistema-chamados-m2:/root/.m2 \
  -w /workspace \
  maven:3.9-eclipse-temurin-17 \
  mvn -B verify

echo
echo "==> TODOS OS TESTES PASSARAM."
echo "    Relatorios de cobertura (JaCoCo): */target/site/jacoco/index.html"
