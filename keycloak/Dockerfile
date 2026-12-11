# ---------- 1) compila o plugin (User Storage SPI) ----------
FROM maven:3.9-eclipse-temurin-21 AS spi
WORKDIR /build
COPY legacy-user-spi/pom.xml .
RUN mvn -B -q dependency:go-offline
COPY legacy-user-spi/src ./src
RUN mvn -B -q package

# ---------- 2) imagem do Keycloak com plugin + tema ----------
FROM quay.io/keycloak/keycloak:26.8.2 AS builder
ENV KC_DB=postgres \
    KC_HEALTH_ENABLED=true \
    KC_METRICS_ENABLED=true
COPY --from=spi /build/target/legacy-user-spi.jar /opt/keycloak/providers/
COPY keycloak/themes/ /opt/keycloak/themes/
# "build" otimiza o Keycloak para produção (pré-processa providers e config)
RUN /opt/keycloak/bin/kc.sh build

FROM quay.io/keycloak/keycloak:26.8.2
COPY --from=builder /opt/keycloak/ /opt/keycloak/
COPY keycloak/realm/ /opt/keycloak/data/import/
ENTRYPOINT ["/opt/keycloak/bin/kc.sh"]
