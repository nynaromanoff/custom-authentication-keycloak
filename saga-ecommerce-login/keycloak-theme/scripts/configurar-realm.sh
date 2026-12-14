#!/bin/bash
# Configura o realm do saga-ecommerce. Roda dentro da imagem do Keycloak (usa o kcadm.sh)
# no serviço "keycloak-config" do docker-compose, e pode rodar quantas vezes quiser.
#
# 1. Tela de login: tema meu-tema, nome exibido, pt-BR,
#    cadastro só pelo customer-service (registrationAllowed=false) e login por e-mail.
# 2. Login com Google e Microsoft (Outlook), se GOOGLE_CLIENT_ID / MICROSOFT_CLIENT_ID estiverem definidos.
#    O login social é só para quem JÁ é cliente (cadastrado pelo POST /api/v1/customers):
#      - Google: vincula automaticamente pelo e-mail (o Google confirma o e-mail).
#      - Microsoft: no 1º login pede a senha do cliente para vincular (o e-mail da Microsoft
#        não é confiável em contas corporativas de outros tenants).
#    E-mail sem cadastro: a tela avisa para criar a conta. Nenhum usuário é criado sem CPF/Customer.
set -euo pipefail

KEYCLOAK_URL="${KEYCLOAK_URL:-http://keycloak:8080}"
REALM="${KEYCLOAK_REALM:-saga-ecommerce}"
ADMIN_REALM="${KEYCLOAK_ADMIN_REALM:-master}"
ADMIN_USER="${KEYCLOAK_ADMIN_USERNAME:-admin}"
ADMIN_PASSWORD="${KEYCLOAK_PASSWORD:-admin}"
NOME_EXIBIDO="${NOME_EXIBIDO:-Saga E-commerce}"
ESPERA_MAXIMA="${ESPERA_MAXIMA:-300}"   # segundos esperando o Keycloak e o realm

GOOGLE_CLIENT_ID="${GOOGLE_CLIENT_ID:-}"
GOOGLE_CLIENT_SECRET="${GOOGLE_CLIENT_SECRET:-}"
MICROSOFT_CLIENT_ID="${MICROSOFT_CLIENT_ID:-}"
MICROSOFT_CLIENT_SECRET="${MICROSOFT_CLIENT_SECRET:-}"
MICROSOFT_TENANT_ID="${MICROSOFT_TENANT_ID:-common}"

KCADM_CONFIG=/tmp/kcadm.config
kc() { /opt/keycloak/bin/kcadm.sh "$@" --config "$KCADM_CONFIG"; }

# ---------------------------------------------------------------- espera
echo "Aguardando Keycloak em ${KEYCLOAK_URL} e o realm ${REALM}..."
inicio=$(date +%s)
until kc config credentials --server "$KEYCLOAK_URL" --realm "$ADMIN_REALM" \
        --user "$ADMIN_USER" --password "$ADMIN_PASSWORD" >/dev/null 2>&1 \
      && kc get "realms/${REALM}" --fields realm >/dev/null 2>&1; do
  if (( $(date +%s) - inicio >= ESPERA_MAXIMA )); then
    echo "AVISO: realm ${REALM} não apareceu em ${ESPERA_MAXIMA}s. Nada foi configurado." >&2
    exit 0
  fi
  sleep 5
done

# ---------------------------------------------------------------- 1. tela de login
kc update "realms/${REALM}" \
  -s loginTheme=meu-tema \
  -s "displayName=${NOME_EXIBIDO}" \
  -s internationalizationEnabled=true \
  -s 'supportedLocales=["pt-BR","en"]' \
  -s defaultLocale=pt-BR \
  -s registrationAllowed=false \
  -s registrationEmailAsUsername=true
echo "OK: tema meu-tema no realm ${REALM}."

# ---------------------------------------------------------------- 2. fluxos do 1º login social
fluxo_existe() {
  kc get authentication/flows -r "$REALM" --fields alias --format csv --noquotes | grep -qx "$1"
}

# uso: criar_fluxo <alias> <descrição> <authenticator> [<authenticator> ...]  (todos REQUIRED, nessa ordem)
criar_fluxo() {
  local alias=$1 descricao=$2; shift 2
  if fluxo_existe "$alias"; then
    echo "OK: fluxo ${alias} já existe."
    return
  fi
  local flow_id prioridade=10
  flow_id=$(kc create authentication/flows -r "$REALM" -i \
    -s "alias=${alias}" -s "description=${descricao}" \
    -s providerId=basic-flow -s topLevel=true -s builtIn=false)
  for authenticator in "$@"; do
    kc create authentication/executions -r "$REALM" \
      -s "parentFlow=${flow_id}" -s "authenticator=${authenticator}" \
      -s requirement=REQUIRED -s "priority=${prioridade}" -s authenticatorFlow=false >/dev/null
    prioridade=$((prioridade + 10))
  done
  echo "OK: fluxo ${alias} criado."
}

criar_fluxo social-vincular-automatico \
  "1º login social: vincula ao cliente com o mesmo e-mail (só clientes já cadastrados)" \
  idp-detect-existing-broker-user idp-auto-link

criar_fluxo social-confirmar-senha \
  "1º login social: pede a senha do cliente com o mesmo e-mail antes de vincular" \
  idp-detect-existing-broker-user idp-username-password-form saga-idp-link-same-user

# ---------------------------------------------------------------- 3. provedores
# uso: salvar_idp <alias> <json>  (cria ou atualiza)
salvar_idp() {
  local alias=$1 json=$2
  if kc get "identity-provider/instances/${alias}" -r "$REALM" >/dev/null 2>&1; then
    printf '%s' "$json" | kc update "identity-provider/instances/${alias}" -r "$REALM" -f -
    echo "OK: login com ${alias} atualizado."
  else
    printf '%s' "$json" | kc create identity-provider/instances -r "$REALM" -f - >/dev/null
    echo "OK: login com ${alias} criado."
  fi
}

if [[ -n "$GOOGLE_CLIENT_ID" ]]; then
  salvar_idp google "$(cat <<JSON
{
  "alias": "google", "providerId": "google", "displayName": "Google",
  "enabled": true, "trustEmail": true, "storeToken": false, "linkOnly": false, "hideOnLogin": false,
  "firstBrokerLoginFlowAlias": "social-vincular-automatico",
  "config": {
    "clientId": "${GOOGLE_CLIENT_ID}", "clientSecret": "${GOOGLE_CLIENT_SECRET}",
    "defaultScope": "openid profile email", "syncMode": "IMPORT", "guiOrder": "1"
  }
}
JSON
)"
else
  echo "Google: GOOGLE_CLIENT_ID vazio, nada alterado."
fi

if [[ -n "$MICROSOFT_CLIENT_ID" ]]; then
  salvar_idp microsoft "$(cat <<JSON
{
  "alias": "microsoft", "providerId": "microsoft", "displayName": "Microsoft (Outlook)",
  "enabled": true, "trustEmail": false, "storeToken": false, "linkOnly": false, "hideOnLogin": false,
  "firstBrokerLoginFlowAlias": "social-confirmar-senha",
  "config": {
    "clientId": "${MICROSOFT_CLIENT_ID}", "clientSecret": "${MICROSOFT_CLIENT_SECRET}",
    "tenantId": "${MICROSOFT_TENANT_ID}",
    "defaultScope": "openid profile email User.Read", "syncMode": "IMPORT", "guiOrder": "2"
  }
}
JSON
)"
else
  echo "Microsoft: MICROSOFT_CLIENT_ID vazio, nada alterado."
fi

echo "Pronto. URIs de redirecionamento para cadastrar nos consoles:"
echo "  Google:    <URL pública do Keycloak>/realms/${REALM}/broker/google/endpoint"
echo "  Microsoft: <URL pública do Keycloak>/realms/${REALM}/broker/microsoft/endpoint"
