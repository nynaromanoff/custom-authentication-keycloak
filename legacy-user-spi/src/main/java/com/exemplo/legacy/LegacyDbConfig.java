package com.exemplo.legacy;

import org.keycloak.component.ComponentModel;

/** Configuração do provider, preenchida em User federation &gt; legacy-db no Admin Console. */
record LegacyDbConfig(String jdbcUrl, String dbUser, String dbPassword,
                      int maxPoolSize, int bcryptCost) {

    static final String JDBC_URL = "jdbcUrl";
    static final String DB_USER = "dbUser";
    static final String DB_PASSWORD = "dbPassword";
    static final String MAX_POOL_SIZE = "maxPoolSize";
    static final String BCRYPT_COST = "bcryptCost";

    static final int DEFAULT_POOL_SIZE = 10;
    static final int DEFAULT_BCRYPT_COST = 12;

    static LegacyDbConfig from(ComponentModel model) {
        return new LegacyDbConfig(
                model.get(JDBC_URL),
                model.get(DB_USER),
                model.get(DB_PASSWORD),
                model.get(MAX_POOL_SIZE, DEFAULT_POOL_SIZE),
                model.get(BCRYPT_COST, DEFAULT_BCRYPT_COST));
    }
}
