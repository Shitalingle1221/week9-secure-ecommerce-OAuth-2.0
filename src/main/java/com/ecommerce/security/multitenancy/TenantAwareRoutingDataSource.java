package com.ecommerce.security.multitenancy;

import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

public class TenantAwareRoutingDataSource extends AbstractRoutingDataSource {

    private static final String DEFAULT_TENANT = "default";

    public TenantAwareRoutingDataSource(DataSource defaultDataSource, Map<String, DataSource> tenantDataSources) {
        Map<Object, Object> targetDataSources = new HashMap<>();
        targetDataSources.put(DEFAULT_TENANT, defaultDataSource);
        targetDataSources.putAll(tenantDataSources);
        
        setTargetDataSources(targetDataSources);
        setDefaultTargetDataSource(defaultDataSource);
    }

    @Override
    protected Object determineCurrentLookupKey() {
        String tenant = TenantContext.getCurrentTenant();
        return tenant != null ? tenant : DEFAULT_TENANT;
    }
}
