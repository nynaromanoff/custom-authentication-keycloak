package com.nynaromanoff.customer_service.config;

import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Um único cliente da API Admin do Keycloak para toda a aplicação.
 * Antes era criado um por cadastro e nunca fechado: cada um deixava uma conexão aberta.
 * Este reaproveita conexões e o token de admin (renovado sozinho) e é fechado ao desligar a aplicação.
 */
@Configuration
public class KeycloakAdminConfig {

    @Bean(destroyMethod = "close")
    public Keycloak keycloakAdmin(
            @Value("${keycloak.server-url}") String serverUrl,
            @Value("${keycloak.admin-realm}") String adminRealm,
            @Value("${keycloak.username}") String adminUser,
            @Value("${keycloak.password}") String adminPassword,
            @Value("${keycloak.client-id}") String adminClientId) {

        return KeycloakBuilder.builder()
                .serverUrl(serverUrl)
                .realm(adminRealm)
                .username(adminUser)
                .password(adminPassword)
                .clientId(adminClientId)
                .build();
    }
}
