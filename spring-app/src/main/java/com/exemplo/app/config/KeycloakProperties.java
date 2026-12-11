package com.exemplo.app.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Propriedades {@code app.keycloak.*} do application.yml. */
@ConfigurationProperties(prefix = "app.keycloak")
public record KeycloakProperties(String publicUrl, String internalUrl, String realm) {

    /** Valor do claim "iss" dos tokens (sempre a URL pública). */
    public String issuer() {
        return publicUrl + "/realms/" + realm;
    }

    public String endSessionEndpoint() {
        return issuer() + "/protocol/openid-connect/logout";
    }
}
