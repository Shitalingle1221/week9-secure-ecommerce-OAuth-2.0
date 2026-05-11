package com.ecommerce.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JwtResponse {
    
    private String token;
    private String refreshToken;
    private String type = "Bearer";
    private Long expiresIn;
    private String username;
    private String email;
    private String tenantId;
    private String[] roles;
    
    public static class JwtResponseBuilder {
        private String token;
        private String refreshToken;
        private String type = "Bearer";
        private Long expiresIn;
        private String username;
        private String email;
        private String tenantId;
        private String[] roles;
        
        public JwtResponseBuilder token(String token) {
            this.token = token;
            return this;
        }
        
        public JwtResponseBuilder refreshToken(String refreshToken) {
            this.refreshToken = refreshToken;
            return this;
        }
        
        public JwtResponseBuilder type(String type) {
            this.type = type;
            return this;
        }
        
        public JwtResponseBuilder expiresIn(Long expiresIn) {
            this.expiresIn = expiresIn;
            return this;
        }
        
        public JwtResponseBuilder username(String username) {
            this.username = username;
            return this;
        }
        
        public JwtResponseBuilder email(String email) {
            this.email = email;
            return this;
        }
        
        public JwtResponseBuilder tenantId(String tenantId) {
            this.tenantId = tenantId;
            return this;
        }
        
        public JwtResponseBuilder roles(String[] roles) {
            this.roles = roles;
            return this;
        }
        
        public JwtResponse build() {
            JwtResponse response = new JwtResponse();
            response.token = this.token;
            response.refreshToken = this.refreshToken;
            response.type = this.type;
            response.expiresIn = this.expiresIn;
            response.username = this.username;
            response.email = this.email;
            response.tenantId = this.tenantId;
            response.roles = this.roles;
            return response;
        }
    }
    
    public static JwtResponseBuilder builder() {
        return new JwtResponseBuilder();
    }
    
    public static JwtResponse of(String token, String refreshToken, String username, String email, 
                               String tenantId, String[] roles, Long expiresIn) {
        return JwtResponse.builder()
                .token(token)
                .refreshToken(refreshToken)
                .username(username)
                .email(email)
                .tenantId(tenantId)
                .roles(roles)
                .expiresIn(expiresIn)
                .build();
    }
}
