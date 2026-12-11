package com.exemplo.legacy;

import com.zaxxer.hikari.HikariDataSource;
import org.keycloak.component.ComponentModel;
import org.keycloak.component.ComponentValidationException;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.provider.ProviderConfigurationBuilder;
import org.keycloak.storage.UserStorageProviderFactory;

import java.util.List;

/**
 * Registra o provider "legacy-db". Aparece em Admin Console &gt; User federation.
 */
public class LegacyUserStorageProviderFactory
        implements UserStorageProviderFactory<LegacyUserStorageProvider> {

    public static final String PROVIDER_ID = "legacy-db";

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public String getHelpText() {
        return "Usuários e senhas (BCrypt) da tabela usuarios do banco legado PostgreSQL";
    }

    @Override
    public LegacyUserStorageProvider create(KeycloakSession session, ComponentModel model) {
        LegacyDbConfig cfg = LegacyDbConfig.from(model);
        LegacyUserRepository repo = new LegacyUserRepository(DataSourceRegistry.get(model.getId(), cfg));
        return new LegacyUserStorageProvider(session, model, repo, new BcryptPasswordHasher(cfg.bcryptCost()));
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return ProviderConfigurationBuilder.create()
                .property()
                    .name(LegacyDbConfig.JDBC_URL).label("JDBC URL")
                    .helpText("Ex.: jdbc:postgresql://legacy-db:5432/legado")
                    .type(ProviderConfigProperty.STRING_TYPE)
                    .defaultValue("jdbc:postgresql://legacy-db:5432/legado")
                    .required(true)
                    .add()
                .property()
                    .name(LegacyDbConfig.DB_USER).label("Usuário do banco")
                    .type(ProviderConfigProperty.STRING_TYPE)
                    .required(true)
                    .add()
                .property()
                    .name(LegacyDbConfig.DB_PASSWORD).label("Senha do banco")
                    .type(ProviderConfigProperty.PASSWORD)
                    .secret(true)
                    .add()
                .property()
                    .name(LegacyDbConfig.MAX_POOL_SIZE).label("Máx. conexões")
                    .type(ProviderConfigProperty.STRING_TYPE)
                    .defaultValue(String.valueOf(LegacyDbConfig.DEFAULT_POOL_SIZE))
                    .add()
                .property()
                    .name(LegacyDbConfig.BCRYPT_COST).label("Custo BCrypt")
                    .helpText("Entre 10 e 16. Hashes com custo menor são regravados no próximo login.")
                    .type(ProviderConfigProperty.STRING_TYPE)
                    .defaultValue(String.valueOf(LegacyDbConfig.DEFAULT_BCRYPT_COST))
                    .add()
                .build();
    }

    /** Testa a conexão quando a configuração é salva no Admin Console. */
    @Override
    public void validateConfiguration(KeycloakSession session, RealmModel realm, ComponentModel model)
            throws ComponentValidationException {
        LegacyDbConfig cfg;
        try {
            cfg = LegacyDbConfig.from(model);
            new BcryptPasswordHasher(cfg.bcryptCost());
        } catch (RuntimeException e) {
            throw new ComponentValidationException("Configuração inválida: " + e.getMessage());
        }
        if (cfg.jdbcUrl() == null || !cfg.jdbcUrl().startsWith("jdbc:postgresql:")) {
            throw new ComponentValidationException("A JDBC URL deve começar com jdbc:postgresql:");
        }
        try (HikariDataSource ds = DataSourceRegistry.create("validate", cfg)) {
            new LegacyUserRepository(ds).ping();
        } catch (RuntimeException e) {
            throw new ComponentValidationException("Falha ao conectar no banco legado: " + e.getMessage());
        }
    }

    @Override
    public void onUpdate(KeycloakSession session, RealmModel realm, ComponentModel oldModel, ComponentModel newModel) {
        DataSourceRegistry.close(newModel.getId());   // recria o pool com a nova config
    }

    @Override
    public void preRemove(KeycloakSession session, RealmModel realm, ComponentModel model) {
        DataSourceRegistry.close(model.getId());
    }

    @Override
    public void close() {
        DataSourceRegistry.closeAll();
    }
}
