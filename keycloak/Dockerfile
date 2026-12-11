# ---------- 1) compila o plugin (User Storage SPI) ----------
FROM maven:3.9-eclipse-temurin-21 AS spi
WORKDIR /build
COPY legacy-user-spi/pom.xml .
RUN mvn -B -q dependency:go-offline
COPY legacy-user-spi/src ./src
RUN mvn -B -q package

# ---------- 2) compila o tema de login em React (Keycloakify) ----------
# O Keycloakify usa Node para o build do React e Maven para empacotar o .jar
FROM node:22-bookworm AS theme
RUN apt-get update \
 && apt-get install -y --no-install-recommends maven \
 && rm -rf /var/lib/apt/lists/*
WORKDIR /build
COPY keycloak-theme/package.json keycloak-theme/package-lock.json ./
RUN npm ci --ignore-scripts --no-audit --no-fund
COPY keycloak-theme/ ./
RUN npm run build-keycloak-theme

# ---------- 3) imagem do Keycloak com plugin + tema ----------
FROM quay.io/keycloak/keycloak:26.8.2 AS builder
ENV KC_DB=postgres \
    KC_HEALTH_ENABLED=true \
    KC_METRICS_ENABLED=true
COPY --from=spi   /build/target/legacy-user-spi.jar   /opt/keycloak/providers/
COPY --from=theme /build/dist_keycloak/meu-tema.jar   /opt/keycloak/providers/
# "build" otimiza o Keycloak para produção (pré-processa providers e config)
RUN /opt/keycloak/bin/kc.sh build

FROM quay.io/keycloak/keycloak:26.8.2
COPY --from=builder /opt/keycloak/ /opt/keycloak/
COPY keycloak/realm/ /opt/keycloak/data/import/
ENTRYPOINT ["/opt/keycloak/bin/kc.sh"]
