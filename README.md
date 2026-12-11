# Spring Boot 3.3.3 + Keycloak 26.8.2 + banco legado PostgreSQL

Login com **tela customizada** no Keycloak, com usuário e senha ou com **Google / Microsoft (Outlook)**. Os **usuários, as senhas (BCrypt) e os perfis**
continuam no banco legado: o Keycloak consulta esse banco por um plugin (User Storage SPI).

```
Navegador ──► Spring Boot :8081 ──(OIDC + PKCE)──► Keycloak :8080 ── tema "meu-tema"
                                                       │
                                                       └─ plugin legacy-db ──► Postgres legado :5433
```

![Tela de login](docs/tela-login.png)

## Subir tudo

Pré-requisito: Docker com Compose.

```bash
cp .env.example .env
```
```bash
docker compose up -d --build
```

O primeiro build demora alguns minutos, porque o Maven compila o plugin e o app dentro do Docker.

| URL | O que é |
|---|---|
| http://localhost:8081 | App Spring Boot |
| http://localhost:8080 | Keycloak (Admin Console: `admin` / `admin`) |
| http://localhost:8025 | Mailpit: caixa de e-mail fake para o "esqueci minha senha" |
| `localhost:5433` | Postgres legado (`legado` / `legado`, banco `legado`) |

### Usuários de teste (senha `Senha@123`)

| Login | Perfis | Observação |
|---|---|---|
| `maria` | ADMIN, USUARIO | acessa `/admin` |
| `joao` | USUARIO | `/admin` responde 403 |
| `ana` | USUARIO | hash com custo 10, regravado com custo 12 no 1º login |
| `pedro` | USUARIO | `ativo = false`, login bloqueado |

Também é possível entrar com o e-mail (`maria@exemplo.com`).

## Estrutura

```
├── docker-compose.yml              # legado + Keycloak + Postgres do Keycloak + Mailpit + app
├── legacy-db/init/                 # schema e dados de exemplo do banco legado
├── legacy-user-spi/                # plugin do Keycloak (Java 21, Maven)
│   └── src/main/java/com/exemplo/legacy/
│       ├── LegacyUserStorageProviderFactory.java  # registra "legacy-db" + campos de config
│       ├── LegacyUserStorageProvider.java         # busca usuário, valida/grava senha
│       ├── LegacyUserAdapter.java                 # usuário do legado visto pelo Keycloak
│       ├── LegacyUserRepository.java              # TODO o SQL do legado fica aqui
│       ├── BcryptPasswordHasher.java              # hash de senha
│       ├── IdpLinkSameUserAuthenticator.java      # trava de segurança do vínculo Microsoft
│       └── DataSourceRegistry.java                # pool de conexões (HikariCP)
├── keycloak/
│   ├── Dockerfile                  # compila o plugin e monta a imagem do Keycloak
│   ├── realm/meu-realm-realm.json  # realm importado no 1º start (client, roles, federation)
│   └── themes/meu-tema/login/      # A TELA DE LOGIN
│       ├── template.ftl            # layout de todas as telas (login, reset, erro...)
│       ├── login.ftl               # formulário de login
│       ├── resources/css/login.css # visual: troque as variáveis em :root
│       ├── resources/img/logo.svg  # seu logo
│       └── messages/               # textos pt-BR / en
└── spring-app/                     # Spring Boot 3.3.3 (oauth2Login)
```

## Customizar a tela de login

O `docker-compose` monta `keycloak/themes/meu-tema` como volume, com o Keycloak em modo dev
(sem cache de tema). Edite o `.ftl` ou o `.css` e recarregue a página com F5. Não precisa rebuild.

- **Cores, fonte e cantos:** variáveis no topo de `resources/css/login.css`.
- **Logo:** substitua `resources/img/logo.svg`.
- **Textos:** `messages/messages_pt_BR.properties`. Qualquer chave padrão do Keycloak pode ser sobrescrita aqui.
- **HTML:** `login.ftl` (formulário) e `template.ftl` (layout com o painel da marca).
  No formulário, mantenha `action="${url.loginAction}"`, `method="post"` e os campos `username`, `password` e `credentialId`.
- As outras telas (esqueci a senha, nova senha, erro, sessão expirada) vêm do tema `base`
  e já usam o seu `template.ftl` e o seu CSS.

## Senhas: BCrypt

- Formato no banco: `$2a$12$...` (60 caracteres). O hash guarda o algoritmo, o custo e o salt.
- O **custo** fica configurável no Admin Console (User federation › Banco legado › Custo BCrypt).
  Quando você aumenta o custo, os hashes antigos são regravados automaticamente no próximo login.
- A **política de senha** (mínimo de 8 caracteres, 1 maiúscula, 1 dígito, diferente do usuário) é a do realm
  (Realm settings › Authentication › Policies) e também vale para usuários do legado.
- Senhas trocadas pelo "esqueci minha senha" são gravadas no legado (`senha_hash`, `senha_alterada_em`).

### Gerar hash para o sistema legado

Direto no Postgres:
```sql
UPDATE usuarios SET senha_hash = crypt('NovaSenha123', gen_salt('bf', 12)) WHERE login = 'fulano';
```

Em Java, no sistema legado, use a mesma biblioteca do plugin (`at.favre.lib:bcrypt`):
```java
String hash = BCrypt.withDefaults().hashToString(12, senha.toCharArray());
boolean ok  = BCrypt.verifyer().verify(senha.toCharArray(), hash).verified;
```
O `BCryptPasswordEncoder(12)` do Spring Security gera hashes compatíveis.

### Migrar senhas que hoje estão em outro formato

Se o legado já tiver senhas em MD5/SHA, implemente a verificação do formato antigo em
`LegacyUserStorageProvider.isValid()` e, quando a senha bater, grave `hasher.hash(raw)`.
É o mesmo mecanismo do rehash. Assim cada usuário migra para BCrypt no próprio login.

## Usar o seu banco legado de verdade

1. Ajuste o SQL em `LegacyUserRepository.java` (nomes de tabela e colunas).
2. Dê ao usuário do Keycloak `SELECT` nas tabelas e `UPDATE` só na coluna da senha
   (veja `legacy-db/init/01-schema.sql`).
3. Configure a conexão: variáveis `LEGACY_DB_URL`, `LEGACY_DB_USER` e `LEGACY_DB_PASSWORD` no compose,
   ou pelo Admin Console (User federation › Banco legado). Ao salvar, o Keycloak testa a conexão.
4. Os perfis da tabela `perfis` precisam existir como **realm roles** com o mesmo nome no Keycloak.

O que fica em cada lugar:

| Dado | Onde fica |
|---|---|
| login, e-mail, nome, sobrenome, ativo | legado (somente leitura no Keycloak) |
| senha | legado (o Keycloak valida e grava) |
| perfis | legado, tabela `usuario_perfis` → realm roles |
| idioma escolhido, required actions, grupos/roles extras | banco do Keycloak |

## Login com Google e Microsoft (Outlook)

Os botões aparecem na tela de login quando o provedor está ligado no `.env`.
Quem entra pelo Google ou pela Microsoft **é o mesmo usuário do legado**, com os mesmos perfis.
O vínculo é feito pelo e-mail.

| Situação | O que acontece |
|---|---|
| **Google**, e-mail existe no legado | vincula automaticamente e entra (o Google garante o e-mail verificado) |
| **Microsoft**, 1º acesso, e-mail existe no legado | pede a **senha do legado uma vez** para confirmar o vínculo; depois entra direto |
| E-mail **não** existe no legado | recusado: "Não encontramos um usuário cadastrado..." |
| Usuário com `ativo = false` | bloqueado, como no login com senha |

Por que a Microsoft pede a senha: contas Microsoft podem trazer um e-mail que não foi verificado.
Vincular direto deixaria alguém criar uma conta Microsoft com o e-mail de outra pessoa e entrar como ela.
O passo `legacy-idp-link-same-user` (do plugin) garante ainda que a senha digitada seja **do dono
daquele e-mail**, e não de outro usuário. Sem ele, o fluxo padrão do Keycloak permitiria isso.

Os fluxos ficam em Authentication › Flows: `social-vincular-automatico` (Google) e
`social-confirmar-senha` (Microsoft).

### 1. Google

1. Abra o [Google Cloud Console](https://console.cloud.google.com/) › APIs e serviços › **Tela de consentimento OAuth**
   e configure o app (tipo "Externo" ou "Interno" se for Google Workspace).
2. Em **Credenciais › Criar credenciais › ID do cliente OAuth**, escolha "Aplicativo da Web".
3. Em URIs de redirecionamento autorizados, informe:
   `http://localhost:8080/realms/meu-realm/broker/google/endpoint`
   (em produção: `https://login.suaempresa.com/realms/meu-realm/broker/google/endpoint`).
4. No `.env`:
   ```
   GOOGLE_ENABLED=true
   GOOGLE_CLIENT_ID=...apps.googleusercontent.com
   GOOGLE_CLIENT_SECRET=...
   GOOGLE_HOSTED_DOMAIN=          # opcional: só aceita contas do seu Google Workspace
   ```

### 2. Microsoft (Outlook.com, Hotmail, Microsoft 365)

1. Abra o [Microsoft Entra admin center](https://entra.microsoft.com/) › Identidade › Aplicativos › **Registros de aplicativo › Novo registro**.
2. Em **Tipos de conta com suporte**, escolha:
   - contas pessoais (Outlook/Hotmail) **e** corporativas → "Contas em qualquer diretório organizacional e contas Microsoft pessoais" → `MICROSOFT_TENANT_ID=common`
   - só pessoais → `consumers`
   - só a sua empresa → "Somente contas deste diretório" → `MICROSOFT_TENANT_ID=<ID do diretório (locatário)>`
3. Em URI de redirecionamento (Web), informe: `http://localhost:8080/realms/meu-realm/broker/microsoft/endpoint`
4. Em **Certificados e segredos › Novo segredo do cliente**, copie o **Valor**.
5. No `.env`:
   ```
   MICROSOFT_ENABLED=true
   MICROSOFT_CLIENT_ID=<ID do aplicativo (cliente)>
   MICROSOFT_CLIENT_SECRET=<valor do segredo>
   MICROSOFT_TENANT_ID=common
   ```

### 3. Aplicar

O realm só é importado no **primeiro** start. Para reimportar com os provedores (isso apaga os dados do Keycloak, mas não o legado):

```bash
docker compose down
```
```bash
docker volume rm keycloak-legacy-auth_keycloak-db-data
```
```bash
docker compose up -d --build
```

Se o Keycloak já estiver em uso, configure pelo Admin Console em Identity providers › Google / Microsoft,
escolhendo o *First login flow* `social-vincular-automatico` (Google) ou `social-confirmar-senha` (Microsoft).

### Gerenciar vínculos

Admin Console › Users › (usuário) › aba **Identity provider links**: mostra e remove vínculos.
Os vínculos ficam no banco do Keycloak; o legado não muda.

## App Spring Boot

- `oauth2Login` com **PKCE S256**: o usuário vai direto para a tela do Keycloak.
- O claim `roles` do ID token vira `ROLE_ADMIN` / `ROLE_USUARIO` (`SecurityConfig.keycloakRolesMapper`).
- Logout em `POST /logout` também encerra a sessão SSO no Keycloak.
- Páginas: `/` (pública), `/perfil`, `/admin` (ADMIN) e `/api/me` (JSON).
- `KEYCLOAK_PUBLIC_URL` é a URL que o navegador usa. `KEYCLOAK_INTERNAL_URL` é a que o app usa
  (dentro do Docker: `http://keycloak:8080`).

Para rodar o app fora do Docker (Keycloak no compose):
```bash
docker compose up -d keycloak
```
```bash
cd spring-app && mvn spring-boot:run
```

## Testes

```bash
cd legacy-user-spi && mvn test
```
```bash
cd spring-app && mvn test
```

## Produção: checklist

- [ ] Rode o Keycloak com `start --optimized` (não `start-dev`), com HTTPS e `KC_HOSTNAME=https://login.suaempresa.com`.
- [ ] Troque **todos** os segredos do `.env`: senha do admin, client secret, senhas dos bancos.
- [ ] Use o SMTP real em Realm settings › Email.
- [ ] Revise a política de senha e o brute force (Realm settings › Security defenses).
- [ ] `KC_LOG_LEVEL` sem `debug`.
- [ ] Nos consoles do Google e da Microsoft, troque as URIs de redirecionamento `localhost` pelo domínio real.
- [ ] Google: publique a tela de consentimento (sai do modo "teste", que só aceita usuários listados).
- [ ] Remova `legacy-db/init/02-seed.sql` (usuários de exemplo).
