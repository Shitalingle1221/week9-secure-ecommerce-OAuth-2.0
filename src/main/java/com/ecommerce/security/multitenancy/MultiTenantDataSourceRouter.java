package com.ecommerce.security.multitenancy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
@Slf4j
public class MultiTenantDataSourceRouter
        extends AbstractRoutingDataSource {

    private final ApplicationInstanceConfig instanceConfig;

    private final TenantRoutingService tenantRoutingService;

    private static final Logger log =
            LoggerFactory.getLogger(
                    MultiTenantDataSourceRouter.class
            );

    /**
     * All datasource storage
     */
    private final Map<Object, Object> dataSources =
            new ConcurrentHashMap<>();

    /**
     * Tenant-specific datasource storage
     */
    private final Map<String, DataSource> tenantDataSources =
            new ConcurrentHashMap<>();

    /**
     * Constants
     */
    private static final String DEFAULT_TENANT =
            "default";

    private static final String SHARED_TENANT =
            "shared";

    /**
     * Initialize all datasources
     */
    public void initializeDataSources(
            DataSource defaultDataSource,
            Map<String, DataSource> tenantSpecificDataSources
    ) {

        // Default datasource
        dataSources.put(
                DEFAULT_TENANT,
                defaultDataSource
        );

        // Shared datasource
        dataSources.put(
                SHARED_TENANT,
                defaultDataSource
        );

        // Tenant datasources
        if (tenantSpecificDataSources != null) {

            dataSources.putAll(
                    tenantSpecificDataSources
            );

            tenantDataSources.putAll(
                    tenantSpecificDataSources
            );
        }

        // Spring routing datasource setup
        setTargetDataSources(
                dataSources
        );

        setDefaultTargetDataSource(
                defaultDataSource
        );

        try {

            super.afterPropertiesSet();

        } catch (Exception e) {

            log.warn(
                    "afterPropertiesSet already called: {}",
                    e.getMessage()
            );
        }

        log.info(
                "Initialized Multi-Tenant Data Source Router with {} data sources",
                dataSources.size()
        );
    }

    /**
     * Determine routing datasource
     */
    @Override
    protected Object determineCurrentLookupKey() {

        String tenant =
                TenantContext.getCurrentTenant();

        String instance =
                TenantContext.getCurrentInstance();

        if (tenant == null) {

            log.debug(
                    "No tenant context found, using default data source"
            );

            return DEFAULT_TENANT;
        }

        String lookupKey =
                determineLookupKey(
                        tenant,
                        instance
                );

        log.debug(
                "Routing to data source: {} for tenant: {} on instance: {}",
                lookupKey,
                tenant,
                instance
        );

        return lookupKey;
    }

    /**
     * Determine datasource key
     */
    private String determineLookupKey(
            String tenant,
            String instance
    ) {

        // 1. Instance-specific datasource
        String instanceKey =
                instance + ":" + tenant;

        if (dataSources.containsKey(
                instanceKey
        )) {

            return instanceKey;
        }

        // 2. Tenant datasource
        if (tenantDataSources.containsKey(
                tenant
        )) {

            return tenant;
        }

        // 3. Shared datasource
        if (dataSources.containsKey(
                SHARED_TENANT
        )) {

            return SHARED_TENANT;
        }

        // 4. Default datasource
        return DEFAULT_TENANT;
    }

    /**
     * Add datasource dynamically
     */
    public void addTenantDataSource(
            String tenantId,
            DataSource dataSource
    ) {

        dataSources.put(
                tenantId,
                dataSource
        );

        tenantDataSources.put(
                tenantId,
                dataSource
        );

        log.info(
                "Added datasource for tenant: {}",
                tenantId
        );
    }

    /**
     * Remove datasource dynamically
     */
    public void removeTenantDataSource(
            String tenantId
    ) {

        dataSources.remove(
                tenantId
        );

        tenantDataSources.remove(
                tenantId
        );

        // Remove instance-specific datasource
        dataSources.entrySet().removeIf(
                entry ->
                        entry.getKey()
                                .toString()
                                .endsWith(":" + tenantId)
        );

        log.info(
                "Removed datasource for tenant: {}",
                tenantId
        );
    }

    /**
     * Get tenant datasource
     */
    public DataSource getTenantDataSource(
            String tenantId
    ) {

        Object key =
                determineLookupKey(
                        tenantId,
                        TenantContext.getCurrentInstance()
                );

        return (DataSource)
                dataSources.get(key);
    }

    /**
     * Get all tenant datasources
     */
    public Map<String, DataSource> getTenantDataSources() {

        return new HashMap<>(
                tenantDataSources
        );
    }

    /**
     * Check dedicated datasource
     */
    public boolean hasDedicatedDataSource(
            String tenantId
    ) {

        return tenantDataSources.containsKey(
                tenantId
        );
    }

    /**
     * Routing statistics
     */
    public Map<String, Object> getRoutingStatistics() {

        Map<String, Object> stats =
                new HashMap<>();

        stats.put(
                "totalDataSources",
                dataSources.size()
        );

        stats.put(
                "tenantDataSources",
                tenantDataSources.size()
        );

        stats.put(
                "availableTenants",
                tenantDataSources.keySet()
        );

        stats.put(
                "currentTenant",
                TenantContext.getCurrentTenant()
        );

        stats.put(
                "currentInstance",
                TenantContext.getCurrentInstance()
        );

        stats.put(
                "currentLookupKey",
                determineCurrentLookupKey()
        );

        return stats;
    }

    /**
     * Datasource health check
     */
    public Map<String, Boolean> healthCheck() {

        Map<String, Boolean> healthStatus =
                new HashMap<>();

        for (Map.Entry<Object, Object> entry :
                dataSources.entrySet()) {

            String key =
                    entry.getKey().toString();

            DataSource dataSource =
                    (DataSource) entry.getValue();

            try {

                if (dataSource.getConnection() != null) {

                    healthStatus.put(
                            key,
                            true
                    );

                    log.debug(
                            "Datasource {} healthy",
                            key
                    );

                } else {

                    healthStatus.put(
                            key,
                            false
                    );
                }

            } catch (Exception e) {

                log.warn(
                        "Health check failed for datasource {}: {}",
                        key,
                        e.getMessage()
                );

                healthStatus.put(
                        key,
                        false
                );
            }
        }

        return healthStatus;
    }

    /**
     * Expose datasource map
     */
    @Override
    public Map<Object, DataSource> getResolvedDataSources() {

        Map<Object, DataSource> resolved =
                new HashMap<>();

        for (Map.Entry<Object, Object> entry :
                dataSources.entrySet()) {

            if (entry.getValue() instanceof DataSource dataSource) {

                resolved.put(
                        entry.getKey(),
                        dataSource
                );
            }
        }

        return resolved;
    }

    /**
     * Bean initialization
     */
    @Override
    public void afterPropertiesSet() {

        if (dataSources != null &&
                !dataSources.isEmpty()) {

            setTargetDataSources(
                    dataSources
            );

            super.afterPropertiesSet();

            log.info(
                    "Multi-Tenant Data Source Router initialized with {} data sources",
                    dataSources.size()
            );

        } else {

            log.info(
                    "Multi-Tenant Data Source Router bean created, waiting for datasource initialization"
            );
        }
    }
}