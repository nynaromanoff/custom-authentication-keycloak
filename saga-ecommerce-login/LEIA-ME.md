# Login customizado (React) + Google/Microsoft para os clientes do saga-ecommerce

Copie para a pasta do seu `docker-compose.yml`:

```
keycloak-theme/                 # Keycloak 26.0.2: tela React, extensão do login social e script de configuração
docker-compose.keycloak.yml     # blocos para colar no seu docker-compose.yml
.env.example                    # variáveis (copie para .env)
```

O `customer-service` não muda para isto.

## Como funciona

| | |
|---|---|
| **Cadastro** | só pelo front → `POST /api/v1/customers`, que cria o usuário no Keycloak e o `Customer` com CPF. O "Criar conta" da tela leva para `CADASTRO_URL` |
| **E-mail e senha** | tela React do Keycloak |
| **Google** | só para quem já é cliente: o Google confirma o e-mail e a conta é vinculada automaticamente ao cliente com o mesmo e-mail |
| **Microsoft** | só para quem já é cliente: no 1º acesso pede a **senha da loja** para vincular, depois entra direto. O e-mail vindo de contas Microsoft corporativas de outras empresas não é confiável |
| **E-mail sem cadastro** | recusado com "Não encontramos uma conta com este e-mail… crie sua conta". Não cria usuário no Keycloak sem `Customer`/CPF (o `/me` daria 404) |

A extensão `keycloak-theme/extensions` (Java) garante que, no vínculo da Microsoft, a senha digitada seja do cliente
dono do e-mail. Sem ela, alterando o formulário daria para vincular a conta Microsoft a outro cliente.

## 1. Docker

1. No `docker-compose.yml`, troque o serviço `keycloak` pelo bloco de `docker-compose.keycloak.yml` e adicione o `keycloak-config`.
   Se você já tinha colocado o `keycloak-tema` da versão anterior, apague-o: o `keycloak-config` faz o trabalho dele.
2. Crie o `.env` a partir do `.env.example` (pode começar sem Google/Microsoft: os campos vazios são ignorados).
3. Suba:
   ```bash
   docker compose up -d --build keycloak keycloak-config
   ```
4. Confira:
   ```bash
   docker compose logs keycloak-config
   ```
   O log deve terminar com `OK: login com google criado.`, `OK: login com microsoft criado.` e `Pronto.`.

O `keycloak-config` espera até 5 min o realm `saga-ecommerce` existir e pode rodar quantas vezes quiser
(cria o que falta e atualiza o resto). Depois de trocar uma credencial no `.env`:

```bash
docker compose up keycloak-config
```

> Seu Keycloak roda `start-dev` sem banco nem volume e perde o realm ao recriar o container.
> Recriando o realm, rode o `keycloak-config` de novo.

## 2. Credenciais do Google

1. https://console.cloud.google.com › APIs e serviços › **Tela de consentimento OAuth** (tipo Externo).
2. **Credenciais › Criar credenciais › ID do cliente OAuth › Aplicativo da Web**.
3. **URIs de redirecionamento autorizados:**
   `http://localhost:8081/realms/saga-ecommerce/broker/google/endpoint`
4. Copie o ID e a chave secreta para `GOOGLE_CLIENT_ID` e `GOOGLE_CLIENT_SECRET` no `.env`.

Enquanto o app estiver em modo "Teste" no Google, só entram os e-mails cadastrados como usuários de teste.

## 3. Credenciais da Microsoft (Outlook, Hotmail, Microsoft 365)

1. https://portal.azure.com › **Microsoft Entra ID › Registros de aplicativo › Novo registro**.
2. **Tipos de conta:** "Contas em qualquer diretório organizacional e contas pessoais da Microsoft".
3. **URI de redirecionamento:** plataforma **Web**,
   `http://localhost:8081/realms/saga-ecommerce/broker/microsoft/endpoint`
4. **Certificados e segredos › Novo segredo do cliente:** copie o **Valor** (não o ID do segredo).
5. No `.env`: `MICROSOFT_CLIENT_ID` = "ID do aplicativo (cliente)", `MICROSOFT_CLIENT_SECRET` = o valor do segredo.
   `MICROSOFT_TENANT_ID=common` aceita qualquer conta Microsoft; troque pelo ID do tenant para aceitar só a sua empresa.

Em produção, troque `http://localhost:8081` nas duas URIs pelo endereço público do Keycloak.

## Dica para o front

Depois do cadastro, mande o cliente para o login com o e-mail preenchido:

```js
keycloak.login({ loginHint: email });
```

## Mexer na tela

```bash
cd keycloak-theme && npm install
```
```bash
cd keycloak-theme && npm run dev
```

Abra http://localhost:5173 (outra porta se o seu front já usa a 5173). A tela usa dados falsos, sem Keycloak:
`?cenario=erro`, `?cenario=vincular` e `?page=login-reset-password.ftl` mostram outras situações.

- Cores: `src/login/login.css` (variáveis em `:root`).
- Textos: `src/login/i18n.ts`.
- Logo: `src/assets/logo.svg`.
- Formulário e botões sociais: `src/login/pages/Login.tsx`.

Para aplicar no Keycloak:
```bash
docker compose up -d --build keycloak
```
