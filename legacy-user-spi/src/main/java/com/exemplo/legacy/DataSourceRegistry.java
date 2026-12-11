package com.exemplo.legacy;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.jboss.logging.Logger;

import javax.sql.DataSource;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Um pool de conexões (HikariCP) por instância do provider configurada no Admin Console.
 * A chave é o id do componente; o pool é recriado quando a configuração muda.
 */
final class DataSourceRegistry {

    private static final Logger LOG = Logger.getLogger(DataSourceRegistry.class);
    private static final Map<String, HikariDataSource> POOLS = new ConcurrentHashMap<>();

    private DataSourceRegistry() { }

    static DataSource get(String componentId, LegacyDbConfig cfg) {
        return POOLS.computeIfAbsent(componentId, id -> create(id, cfg));
    }

    static HikariDataSource create(String name, LegacyDbConfig cfg) {
        HikariConfig hc = new HikariConfig();
        hc.setPoolName("legacy-db-" + name);
        hc.setJdbcUrl(cfg.jdbcUrl());
        hc.setUsername(cfg.dbUser());
        hc.setPassword(cfg.dbPassword());
        hc.setMaximumPoolSize(cfg.maxPoolSize());
        hc.setMinimumIdle(1);
        hc.setConnectionTimeout(5_000);
        hc.setInitializationFailTimeout(-1); // não derruba o Keycloak se o legado estiver fora
        LOG.infof("Criando pool para o banco legado: %s", cfg.jdbcUrl());
        return new HikariDataSource(hc);
    }

    static void close(String componentId) {
        HikariDataSource ds = POOLS.remove(componentId);
        if (ds != null) {
            ds.close();
        }
    }

    static void closeAll() {
        POOLS.keySet().forEach(DataSourceRegistry::close);
    }
}
