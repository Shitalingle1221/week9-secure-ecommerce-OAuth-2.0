package com.ecommerce.config;

import com.ecommerce.security.multitenancy.ApplicationInstanceConfig;
import com.ecommerce.security.multitenancy.MultiTenantDataSourceRouter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class MultiTenantDatabaseConfig {

    private final ApplicationInstanceConfig instanceConfig;
    private final MultiTenantDataSourceRouter dataSourceRouter;
    private static final Logger log = LoggerFactory.getLogger(MultiTenantDatabaseConfig.class);

    @Bean
    @Primary
    public DataSource multiTenantDataSource() {
        // Initialize data sources
        Map<String, DataSource> dataSources = createTenantDataSources();
        DataSource defaultDataSource = dataSources.get("shared");
        
        dataSourceRouter.initializeDataSources(defaultDataSource, dataSources);
        
        return dataSourceRouter;
    }

    private Map<String, DataSource> createTenantDataSources() {
        Map<String, DataSource> dataSources = new HashMap<>();
        
        // Create shared data source
        DataSource sharedDataSource = createDataSource("shared", 
                "jdbc:h2:mem:shared",
                "sa", "");
        dataSources.put("shared", sharedDataSource);
        
        // Create tenant-specific data sources
        if (instanceConfig.isShared()) {
            // Shared instance - create multiple tenant databases
            dataSources.put("tenant1", createDataSource("tenant1",
                    "jdbc:h2:mem:tenant1",
                    "sa", ""));
            
            dataSources.put("tenant2", createDataSource("tenant2",
                    "jdbc:h2:mem:tenant2",
                    "sa", ""));
            
            dataSources.put("tenant3", createDataSource("tenant3",
                    "jdbc:h2:mem:tenant3",
                    "sa", ""));
        } else {
            // Dedicated instance - single tenant database
            String tenantId = instanceConfig.getId().replace("instance", "tenant");
            dataSources.put(tenantId, createDataSource(tenantId,
                    String.format("jdbc:h2:mem:%s", tenantId),
                    "sa", ""));
        }
        
        log.info("Created {} data sources for multi-tenant setup", dataSources.size());
        return dataSources;
    }

    private DataSource createDataSource(String tenantId, String url, String username, String password) {
        return DataSourceBuilder.create()
                .url(url)
                .username(username)
                .password(password)
                .driverClassName("org.h2.Driver")
                .build();
    }
}
