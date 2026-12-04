# MS-AV-03 - Sistema de Gerenciamento de Chamados (Microsserviços + Kafka)

Uma operadora de telecom recebe chamados **técnicos** e **financeiros**. O `ticket-service` recebe o chamado, grava no seu banco e o publica na fila Kafka da categoria. Cada fila é consumida por um microsserviço independente. Todas as configurações ficam centralizadas no `config-server`.

```
                         ┌──────────────── config-server :8888 ────────────────┐
                         │      (porta, Kafka e H2 de cada serviço)            │
                         ▼                        ▼                            ▼
 Cliente ──POST──▶ ticket-service :8081 ──▶ [chamado-tecnico]    ──▶ technical-service :8082
                   (H2 ticketdb)        └─▶ [chamado-financeiro] ──▶ financial-service :8083
                                                                      (H2 próprio em cada um)
```

| Serviço | Porta | Papel |
|---|---|---|
| `config-server` | 8888 | MS 4: Spring Cloud Config Server (perfil `native`) |
| `ticket-service` | 8081 | MS 1: Atendimento e Triagem (produtor Kafka) |
| `technical-service` | 8082 | MS 2: Atendimento Técnico (consome `chamado-tecnico`) |
| `financial-service` | 8083 | MS 3: Atendimento Financeiro (consome `chamado-financeiro`) |
| `kafka` | 9092 | Apache Kafka 3.8 (modo KRaft, sem Zookeeper) |

**Stack:** Java 17 · Spring Boot 3.4.1 · Spring Cloud 2024.0.0 · Spring Kafka · Spring Data JPA · H2 · Docker Compose

---

## Pré-requisito

Somente o **Docker Desktop** instalado e aberto. Não é preciso ter Java nem Maven: a compilação e os testes rodam dentro de containers.

## Como rodar

```bash
docker compose up -d --build     # sobe Kafka + 4 serviços (a 1ª vez demora alguns minutos)
docker compose ps                # acompanha a subida
docker compose down              # desliga tudo
```

## Como verificar que está tudo certo (um comando)

```bash
./scripts/verificar-tudo.sh
```

O script roda as camadas de prova em sequência e para no primeiro erro:

| Camada | Script | O que prova |
|---|---|---|
| 1. Unitários | `scripts/testes.sh` | regra de triagem, publicação, idempotência, validações |
| 2. Integração | `scripts/testes.sh` | API + H2 + **Kafka real embutido**: a mensagem sai do MS 1 e chega no serviço certo |
| 3. Ponta a ponta | `scripts/e2e.sh` | o sistema real no Docker, percorrendo o fluxo inteiro do enunciado |
| 4. Máquina limpa | `.github/workflows/ci.yml` | ao enviar para o GitHub, roda tudo do zero em outro computador |

Os relatórios de cobertura de testes (JaCoCo) ficam em `*/target/site/jacoco/index.html`.

> Com Java 17 e Maven instalados, também dá para rodar só os testes com `mvn verify` na raiz.

---

## Endpoints

### MS 1: ticket-service (`:8081`)

| Método | Rota | Descrição |
|---|---|---|
| POST | `/api/chamados` | Abrir chamado |
| GET | `/api/chamados/{id}` | Consultar chamado |
| GET | `/api/chamados` | Listar chamados |
| GET | `/api/chamados/{id}/historico` | Consultar histórico |
| PATCH | `/api/chamados/{id}/fechar` | *Extra:* fechar chamado (status `FECHADO`) |

```bash
curl -X POST http://localhost:8081/api/chamados -H 'Content-Type: application/json' -d '{
  "nomeCliente": "Maria Silva",
  "email": "maria@email.com",
  "telefone": "11999990000",
  "categoria": "TECNICO",
  "descricao": "Internet lenta a noite"
}'
```

Mensagem publicada no Kafka (tópico `chamado-tecnico`, chave = id):

```json
{"id":1,"nomeCliente":"Maria Silva","descricao":"Internet lenta a noite"}
```

### MS 2: technical-service (`:8082`)

| Método | Rota | Descrição |
|---|---|---|
| PUT | `/api/chamados/tecnico/{id}` | Atualizar chamado |
| GET | `/api/chamados/tecnico/{id}` | Consultar chamado técnico |
| GET | `/api/chamados/tecnico` | Listar chamados técnicos |

```bash
curl -X PUT http://localhost:8082/api/chamados/tecnico/1 -H 'Content-Type: application/json' -d '{
  "tipoConexao": "FIBRA",
  "velocidadeContratada": 500,
  "velocidadeInformada": 50,
  "possuiSinal": true,
  "enderecoInstalacao": "Rua das Flores, 100",
  "necessitaVisita": true
}'
```

### MS 3: financial-service (`:8083`)

| Método | Rota | Descrição |
|---|---|---|
| PUT | `/api/chamados/financeiro/{id}` | Atualizar chamado |
| GET | `/api/chamados/financeiro/{id}` | Consultar chamado financeiro |
| GET | `/api/chamados/financeiro` | Listar chamados financeiros |

```bash
curl -X PUT http://localhost:8083/api/chamados/financeiro/2 -H 'Content-Type: application/json' -d '{
  "numeroFatura": "FAT-2026-0001",
  "valorFatura": 149.90,
  "dataVencimento": "2026-12-10",
  "dataPagamento": "2026-12-08",
  "formaPagamento": "PIX"
}'
```

### MS 4: config-server (`:8888`)

```bash
curl http://localhost:8888/ticket-service/default
curl http://localhost:8888/technical-service/default
curl http://localhost:8888/financial-service/default
```

Os arquivos ficam em `config-server/src/main/resources/config/`. Cada serviço guarda localmente apenas o próprio nome e o endereço do config-server.

**Consoles H2:** `http://localhost:808X/h2-console`. Use as URLs JDBC `jdbc:h2:mem:ticketdb`, `jdbc:h2:mem:technicaldb` ou `jdbc:h2:mem:financialdb`, com usuário `sa` e senha vazia.

**Erros:** `400` para dados inválidos (lista os campos), `404` para chamado inexistente, `409` para fechar um chamado já fechado e `503` quando o Kafka está indisponível.

---

## Decisões de projeto

1. **Consistência banco ↔ fila.** O MS 1 grava o chamado e só confirma depois que o Kafka confirma o recebimento (`acks=all`). Se o Kafka falhar, a transação é desfeita e a API responde `503`. Nunca existe chamado salvo que não foi encaminhado. *Teste: `FalhaKafkaRollbackTest`.*
2. **Consumidores idempotentes.** O id do chamado é a chave nos serviços técnico e financeiro. Se a mesma mensagem chegar duas vezes, ela não duplica nem apaga o que a equipe já preencheu.
3. **Mensagens inválidas não travam a fila.** Um JSON quebrado ou sem id é descartado com log, e o consumo continua.
4. **JSON simples na mensagem.** São só os três campos do enunciado, sem metadados de classe Java. Assim produtor e consumidores ficam independentes.
5. **Histórico.** Registra cada evento do chamado: aberto, encaminhado para a fila e fechado.
6. **Fatura em aberto.** No MS 3, `dataPagamento` e `formaPagamento` são opcionais, porque uma fatura não paga ainda não tem esses dados.
7. **Tópicos criados pelos próprios serviços** na subida, sem depender da criação automática do broker.
8. **Ordem de subida garantida.** O Docker espera o Kafka e o config-server ficarem saudáveis, e os serviços repetem a tentativa caso o config-server ainda não responda.
9. **Observação sobre o enunciado.** Na seção do MS 3, a descrição dos GETs diz "chamado técnico", o que parece um erro de cópia. Foi implementado "chamado financeiro".

A matriz que liga cada requisito ao código e ao teste está em [`REQUISITOS.md`](REQUISITOS.md).
