package com.stanbic.botswana.assetmonitor.platform.multitenancy;

/**
 * Holds the active tenant organization ID for the current request thread.
 */
public final class TenantContext {

    public static final String DEFAULT_TENANT = "ORG-STANBIC-BW";

    private static final ThreadLocal<String> CURRENT_TENANT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setCurrentTenant(String orgId) {
        if (orgId == null || orgId.isBlank()) {
            CURRENT_TENANT.set(DEFAULT_TENANT);
        } else {
            CURRENT_TENANT.set(orgId.trim());
        }
    }

    public static String getCurrentTenant() {
        String tenant = CURRENT_TENANT.get();
        return (tenant == null || tenant.isBlank()) ? DEFAULT_TENANT : tenant;
    }

    public static String getCurrentTenantSchema() {
        return toSchemaName(getCurrentTenant());
    }

    public static String toSchemaName(String orgId) {
        String sanitized = (orgId == null || orgId.isBlank() ? DEFAULT_TENANT : orgId)
                .trim()
                .toLowerCase()
                .replaceAll("[^a-z0-9_]", "_");
        return "tenant_" + sanitized;
    }

    public static void clear() {
        CURRENT_TENANT.remove();
    }
}
