package com.stanbic.botswana.assetmonitor.platform.config;

import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import org.jooq.ConnectionProvider;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Factory for creating tenant-aware jOOQ DSLContext instances with schema isolation.
 */
@Component
public class MultiTenantDslContextFactory {

    private final DataSource dataSource;
    private final SQLDialect dialect;
    private final Map<String, DSLContext> tenantContexts = new ConcurrentHashMap<>();

    public MultiTenantDslContextFactory(DataSource dataSource) {
        this.dataSource = dataSource;
        this.dialect = detectDialect(dataSource);
    }

    private static SQLDialect detectDialect(DataSource dataSource) {
        try (Connection c = dataSource.getConnection()) {
            String dbName = c.getMetaData().getDatabaseProductName();
            if ("H2".equalsIgnoreCase(dbName)) {
                return SQLDialect.H2;
            }
        } catch (SQLException ignored) {
        }
        return SQLDialect.POSTGRES;
    }

    public DSLContext getPlatformContext() {
        return DSL.using(dataSource, dialect);
    }

    public DSLContext getTenantContext(String tenantSchema) {
        return tenantContexts.computeIfAbsent(tenantSchema, this::createTenantContext);
    }

    public DSLContext getCurrentTenantContext() {
        return getTenantContext(TenantContext.getCurrentTenantSchema());
    }

    public void clearTenantContext(String tenantSchema) {
        tenantContexts.remove(tenantSchema);
    }

    private DSLContext createTenantContext(String tenantSchema) {
        return DSL.using(new TenantAwareConnectionProvider(dataSource, tenantSchema), dialect);
    }

    private static class TenantAwareConnectionProvider implements ConnectionProvider {

        private final DataSource dataSource;
        private final String tenantSchema;

        TenantAwareConnectionProvider(DataSource dataSource, String tenantSchema) {
            this.dataSource = dataSource;
            this.tenantSchema = tenantSchema;
        }

        @Override
        public Connection acquire() {
            try {
                Connection connection = dataSource.getConnection();
                String dbName = connection.getMetaData().getDatabaseProductName();
                if ("H2".equalsIgnoreCase(dbName)) {
                    connection.createStatement().execute("SET SCHEMA \"" + tenantSchema + "\"");
                } else {
                    String safe = tenantSchema.replaceAll("[^a-zA-Z0-9_]", "");
                    connection.createStatement().execute("SET search_path TO \"" + safe + "\", public");
                }
                return connection;
            } catch (SQLException e) {
                throw new RuntimeException("Failed to acquire connection for tenant schema: " + tenantSchema, e);
            }
        }

        @Override
        public void release(Connection connection) {
            try {
                if (connection != null && !connection.isClosed()) {
                    String dbName = connection.getMetaData().getDatabaseProductName();
                    if ("H2".equalsIgnoreCase(dbName)) {
                        connection.createStatement().execute("SET SCHEMA PUBLIC");
                    } else {
                        connection.createStatement().execute("SET search_path TO public");
                    }
                    connection.close();
                }
            } catch (SQLException ignored) {
                try {
                    if (connection != null && !connection.isClosed()) {
                        connection.close();
                    }
                } catch (SQLException ignored2) {
                }
            }
        }
    }
}
