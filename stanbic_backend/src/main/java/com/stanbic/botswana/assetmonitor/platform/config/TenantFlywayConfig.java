package com.stanbic.botswana.assetmonitor.platform.config;

import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * Flyway configuration for dual-schema multi-tenancy:
 * - platformFlyway: runs at startup on public schema (classpath:db/migration/platform)
 * - tenantFlyway: template used dynamically when provisioning/migrating tenant schemas
 */
@Configuration
public class TenantFlywayConfig {

    private static final Logger log = LoggerFactory.getLogger(TenantFlywayConfig.class);

    @Value("${spring.flyway.locations:classpath:db/migration/platform}")
    private String platformMigrationLocations;

    @Value("${spring.tenant.flyway.locations:classpath:db/migration/tenant}")
    private String tenantMigrationLocations;

    @Bean(name = "platformFlyway")
    @ConditionalOnProperty(name = "app.flyway.enabled", havingValue = "true", matchIfMissing = true)
    public Flyway platformFlyway(DataSource dataSource) {
        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations(platformMigrationLocations)
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .validateOnMigrate(false)
                .outOfOrder(true)
                .table("flyway_schema_history")
                .schemas("public")
                .createSchemas(true)
                .placeholderReplacement(false)
                .load();

        try {
            int pending = flyway.info().pending().length;
            if (pending > 0) {
                int executed = flyway.migrate().migrationsExecuted;
                log.info("Applied {} platform Flyway migration(s) to public schema", executed);
            }
        } catch (Exception e) {
            log.warn("Platform Flyway migration warning: {}", e.getMessage());
        }
        return flyway;
    }

    @Bean(name = "tenantFlyway")
    public Flyway tenantFlyway(DataSource dataSource) {
        return Flyway.configure()
                .dataSource(dataSource)
                .locations(tenantMigrationLocations)
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .validateOnMigrate(false)
                .outOfOrder(true)
                .table("flyway_schema_history_tenant")
                .placeholderReplacement(false)
                .load();
    }
}
