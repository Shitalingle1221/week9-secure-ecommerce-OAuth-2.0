package com.ecommerce.security.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "oauth2")
public class OAuth2Config {
    
    private String[] authorizedRedirectUris = {
        "http://localhost:3000/oauth2/redirect",
        "http://localhost:8080/oauth2/redirect",
        "https://yourdomain.com/oauth2/redirect"
    };
    
    private String[] allowedOrigins = {
        "http://localhost:3000",
        "http://localhost:8080",
        "https://yourdomain.com"
    };
    
    private boolean autoApprove = false;
    
    public String[] getAuthorizedRedirectUris() {
        return authorizedRedirectUris;
    }
    
    public void setAuthorizedRedirectUris(String[] authorizedRedirectUris) {
        this.authorizedRedirectUris = authorizedRedirectUris;
    }
    
    public String[] getAllowedOrigins() {
        return allowedOrigins;
    }
    
    public void setAllowedOrigins(String[] allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }
    
    public boolean isAutoApprove() {
        return autoApprove;
    }
    
    public void setAutoApprove(boolean autoApprove) {
        this.autoApprove = autoApprove;
    }
}
