package com.ecommerce.security.multitenancy;

public class TenantContext {
    
    private static final ThreadLocal<String> CURRENT_TENANT = new ThreadLocal<>();
    private static final ThreadLocal<String> CURRENT_INSTANCE = new ThreadLocal<>();
    private static final ThreadLocal<String> CURRENT_REGION = new ThreadLocal<>();
    private static final ThreadLocal<String> CURRENT_ZONE = new ThreadLocal<>();

    public static void setCurrentTenant(String tenant) {
        CURRENT_TENANT.set(tenant);
    }

    public static String getCurrentTenant() {
        return CURRENT_TENANT.get();
    }

    public static void setCurrentInstance(String instance) {
        CURRENT_INSTANCE.set(instance);
    }

    public static String getCurrentInstance() {
        return CURRENT_INSTANCE.get();
    }

    public static void setCurrentRegion(String region) {
        CURRENT_REGION.set(region);
    }

    public static String getCurrentRegion() {
        return CURRENT_REGION.get();
    }

    public static void setCurrentZone(String zone) {
        CURRENT_ZONE.set(zone);
    }

    public static String getCurrentZone() {
        return CURRENT_ZONE.get();
    }

    public static boolean hasTenant() {
        return CURRENT_TENANT.get() != null;
    }

    public static boolean isDefaultTenant() {
        return "default".equals(CURRENT_TENANT.get());
    }

    public static boolean isSharedTenant() {
        return "shared".equals(CURRENT_TENANT.get());
    }

    public static String getTenantDatabaseName() {
        String tenant = getCurrentTenant();
        if (tenant == null || "default".equals(tenant)) {
            return "ecommerce_shared";
        }
        return "ecommerce_tenant_" + tenant.toLowerCase();
    }

    public static void clear() {
        CURRENT_TENANT.remove();
        CURRENT_INSTANCE.remove();
        CURRENT_REGION.remove();
        CURRENT_ZONE.remove();
    }

    public static String getFullContext() {
        return String.format("Tenant: %s, Instance: %s, Region: %s, Zone: %s",
                getCurrentTenant(), getCurrentInstance(), getCurrentRegion(), getCurrentZone());
    }
}
