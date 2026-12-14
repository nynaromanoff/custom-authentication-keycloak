# Keycloak 26.0.2 do saga-ecommerce: tela de login React + extensão de login social + script de configuração.

# Etapa 1: gera o meu-tema.jar a partir do React (Keycloakify precisa de Node e Maven).
FROM node:22-bookworm AS tema
RUN apt-get update && apt-get install -y --no-install-recommends maven && rm -rf /var/lib/apt/lists/*
WORKDIR /build
COPY package.json package-lock.json ./
RUN npm ci --ignore-scripts --no-audit --no-fund
COPY . .
RUN npm run build-keycloak-theme

# Etapa 2: extensão Java (trava de segurança do vínculo Microsoft).
FROM maven:3.9-eclipse-temurin-21 AS extensoes
WORKDIR /build
COPY extensions/pom.xml .
RUN mvn -q -B dependency:go-offline
COPY extensions/src ./src
RUN mvn -q -B package

# Etapa 3: Keycloak com tudo em providers/ (start-dev carrega ao iniciar).
FROM quay.io/keycloak/keycloak:26.0.2
COPY --from=tema /build/dist_keycloak/meu-tema.jar /opt/keycloak/providers/
COPY --from=extensoes /build/target/saga-keycloak-extensions.jar /opt/keycloak/providers/
COPY --chmod=755 scripts/configurar-realm.sh /opt/keycloak/scripts/configurar-realm.sh
