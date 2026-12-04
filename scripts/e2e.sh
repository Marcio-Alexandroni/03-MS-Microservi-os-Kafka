#!/usr/bin/env bash
set -u

TICKET="${TICKET_URL:-http://localhost:8081}"
TECNICO="${TECNICO_URL:-http://localhost:8082}"
FINANCEIRO="${FINANCEIRO_URL:-http://localhost:8083}"
CONFIG="${CONFIG_URL:-http://localhost:8888}"

BODY="$(mktemp)"
trap 'rm -f "$BODY"' EXIT
PASSOU=0
FALHOU=0

ok()    { echo "  [OK]    $1"; PASSOU=$((PASSOU + 1)); }
falha() { echo "  [FALHA] $1"; FALHOU=$((FALHOU + 1)); }

req() {
  if [ $# -ge 3 ]; then
    curl -s -o "$BODY" -w '%{http_code}' -X "$1" -H 'Content-Type: application/json' -d "$3" "$2"
  else
    curl -s -o "$BODY" -w '%{http_code}' -X "$1" "$2"
  fi
}

esperar() {
  local i
  for i in $(seq 1 "$4"); do
    if [ "$(req "$1" "$2")" = "$3" ]; then return 0; fi
    sleep 1
  done
  return 1
}

contem() { grep -q -- "$1" "$BODY"; }
extrair_id() { grep -o '"id":[0-9]*' "$BODY" | head -1 | cut -d: -f2; }

echo "==> Aguardando os servicos ficarem prontos (ate 3 minutos)..."
for url in "$CONFIG/actuator/health" "$TICKET/actuator/health" "$TECNICO/actuator/health" "$FINANCEIRO/actuator/health"; do
  if esperar GET "$url" 200 180; then ok "pronto: $url"; else falha "nao respondeu: $url"; fi
done
if [ "$FALHOU" -gt 0 ]; then
  echo "Servicos fora do ar. Veja os logs com: docker compose logs"
  exit 1
fi

echo
echo "==> MS 4 - config-server entrega as configuracoes"
s=$(req GET "$CONFIG/ticket-service/default")
if [ "$s" = "200" ] && contem '8081' && contem 'ticketdb'; then ok "config do ticket-service (porta 8081, H2 ticketdb)"; else falha "config do ticket-service (HTTP $s)"; fi
s=$(req GET "$CONFIG/technical-service/default")
if [ "$s" = "200" ] && contem '8082' && contem 'technicaldb'; then ok "config do technical-service (porta 8082, H2 technicaldb)"; else falha "config do technical-service (HTTP $s)"; fi
s=$(req GET "$CONFIG/financial-service/default")
if [ "$s" = "200" ] && contem '8083' && contem 'financialdb'; then ok "config do financial-service (porta 8083, H2 financialdb)"; else falha "config do financial-service (HTTP $s)"; fi

echo
echo "==> MS 1 - abrir chamado TECNICO"
s=$(req POST "$TICKET/api/chamados" '{"nomeCliente":"Maria Silva","email":"maria@email.com","telefone":"11999990000","categoria":"TECNICO","descricao":"Internet lenta a noite"}')
ID_TEC=$(extrair_id)
if [ "$s" = "201" ] && [ -n "$ID_TEC" ] && contem '"status":"ABERTO"'; then ok "POST /api/chamados TECNICO -> 201, id=$ID_TEC, status ABERTO"; else falha "POST TECNICO (HTTP $s)"; ID_TEC=0; fi

echo "==> MS 1 - abrir chamado FINANCEIRO"
s=$(req POST "$TICKET/api/chamados" '{"nomeCliente":"Joao Pereira","email":"joao@email.com","telefone":"11988887777","categoria":"FINANCEIRO","descricao":"Cobranca em duplicidade"}')
ID_FIN=$(extrair_id)
if [ "$s" = "201" ] && [ -n "$ID_FIN" ]; then ok "POST /api/chamados FINANCEIRO -> 201, id=$ID_FIN"; else falha "POST FINANCEIRO (HTTP $s)"; ID_FIN=0; fi

echo
echo "==> Kafka - cada chamado chega SOMENTE no servico da sua categoria"
if esperar GET "$TECNICO/api/chamados/tecnico/$ID_TEC" 200 30; then
  if contem '"nomeCliente":"Maria Silva"' && contem '"tipoConexao":null'; then ok "chamado $ID_TEC chegou no technical-service (so id, nome e descricao preenchidos)"; else falha "chamado $ID_TEC chegou com conteudo inesperado"; fi
else falha "chamado $ID_TEC NAO chegou no technical-service"; fi

if esperar GET "$FINANCEIRO/api/chamados/financeiro/$ID_FIN" 200 30; then
  if contem '"nomeCliente":"Joao Pereira"' && contem '"numeroFatura":null'; then ok "chamado $ID_FIN chegou no financial-service (so id, nome e descricao preenchidos)"; else falha "chamado $ID_FIN chegou com conteudo inesperado"; fi
else falha "chamado $ID_FIN NAO chegou no financial-service"; fi

sleep 3
s=$(req GET "$FINANCEIRO/api/chamados/financeiro/$ID_TEC")
if [ "$s" = "404" ]; then ok "chamado tecnico $ID_TEC NAO foi para o financial-service"; else falha "chamado tecnico apareceu no financial-service (HTTP $s)"; fi
s=$(req GET "$TECNICO/api/chamados/tecnico/$ID_FIN")
if [ "$s" = "404" ]; then ok "chamado financeiro $ID_FIN NAO foi para o technical-service"; else falha "chamado financeiro apareceu no technical-service (HTTP $s)"; fi

echo
echo "==> MS 2 - atualizar chamado tecnico"
s=$(req PUT "$TECNICO/api/chamados/tecnico/$ID_TEC" '{"tipoConexao":"FIBRA","velocidadeContratada":500,"velocidadeInformada":50,"possuiSinal":true,"enderecoInstalacao":"Rua das Flores, 100","necessitaVisita":true}')
if [ "$s" = "200" ] && contem '"tipoConexao":"FIBRA"' && contem '"necessitaVisita":true'; then ok "PUT /api/chamados/tecnico/$ID_TEC -> 200"; else falha "PUT tecnico (HTTP $s)"; fi
s=$(req GET "$TECNICO/api/chamados/tecnico")
if [ "$s" = "200" ] && contem "\"id\":$ID_TEC[,}]"; then ok "GET /api/chamados/tecnico lista o chamado"; else falha "GET lista tecnico (HTTP $s)"; fi

echo "==> MS 3 - atualizar chamado financeiro"
s=$(req PUT "$FINANCEIRO/api/chamados/financeiro/$ID_FIN" '{"numeroFatura":"FAT-2026-0001","valorFatura":149.90,"dataVencimento":"2026-12-10","dataPagamento":"2026-12-08","formaPagamento":"PIX"}')
if [ "$s" = "200" ] && contem '"formaPagamento":"PIX"' && contem '"dataVencimento":"2026-12-10"'; then ok "PUT /api/chamados/financeiro/$ID_FIN -> 200"; else falha "PUT financeiro (HTTP $s)"; fi
s=$(req GET "$FINANCEIRO/api/chamados/financeiro")
if [ "$s" = "200" ] && contem "\"id\":$ID_FIN[,}]"; then ok "GET /api/chamados/financeiro lista o chamado"; else falha "GET lista financeiro (HTTP $s)"; fi

echo
echo "==> MS 1 - consultas, historico e validacoes"
s=$(req GET "$TICKET/api/chamados/$ID_TEC")
if [ "$s" = "200" ] && contem '"categoria":"TECNICO"'; then ok "GET /api/chamados/$ID_TEC -> 200"; else falha "GET por id (HTTP $s)"; fi
s=$(req GET "$TICKET/api/chamados")
if [ "$s" = "200" ] && contem "\"id\":$ID_TEC[,}]" && contem "\"id\":$ID_FIN[,}]"; then ok "GET /api/chamados lista os dois chamados"; else falha "GET lista (HTTP $s)"; fi
s=$(req GET "$TICKET/api/chamados/$ID_TEC/historico")
if [ "$s" = "200" ] && contem 'Chamado aberto' && contem 'chamado-tecnico'; then ok "GET /api/chamados/$ID_TEC/historico mostra abertura e encaminhamento"; else falha "historico (HTTP $s)"; fi
s=$(req PATCH "$TICKET/api/chamados/$ID_TEC/fechar")
if [ "$s" = "200" ] && contem '"status":"FECHADO"'; then ok "PATCH /api/chamados/$ID_TEC/fechar -> FECHADO"; else falha "fechar (HTTP $s)"; fi
s=$(req POST "$TICKET/api/chamados" '{"nomeCliente":"","email":"invalido","telefone":"","categoria":"TECNICO","descricao":""}')
if [ "$s" = "400" ]; then ok "POST com dados invalidos -> 400"; else falha "validacao (HTTP $s)"; fi
s=$(req POST "$TICKET/api/chamados" '{"nomeCliente":"Ana","email":"ana@email.com","telefone":"11","categoria":"SUPORTE","descricao":"x"}')
if [ "$s" = "400" ]; then ok "POST com categoria inexistente -> 400"; else falha "categoria invalida (HTTP $s)"; fi
s=$(req GET "$TICKET/api/chamados/999999")
if [ "$s" = "404" ]; then ok "GET chamado inexistente -> 404"; else falha "inexistente (HTTP $s)"; fi

echo
echo "======================================"
echo " RESULTADO: $PASSOU ok, $FALHOU falha(s)"
echo "======================================"
[ "$FALHOU" -eq 0 ]
