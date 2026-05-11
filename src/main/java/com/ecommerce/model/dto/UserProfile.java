package com.ecommerce.model.dto;

import com.ecommerce.model.enums.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfile {
    
    private Long id;
    private String email;
    private String name;
    private String imageUrl;
    private UserStatus status;
    private boolean emailVerified;
    private String provider;
    private String tenantId;
    private String tenantName;
    private List<String> roles;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    public static class UserProfileBuilder {
        private Long id;
        private String email;
        private String name;
        private String imageUrl;
        private UserStatus status;
        private boolean emailVerified;
        private String provider;
        private String tenantId;
        private String tenantName;
        private List<String> roles;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        
        public UserProfileBuilder id(Long id) {
            this.id = id;
            return this;
        }
        
        public UserProfileBuilder email(String email) {
            this.email = email;
            return this;
        }
        
        public UserProfileBuilder name(String name) {
            this.name = name;
            return this;
        }
        
        public UserProfileBuilder imageUrl(String imageUrl) {
            this.imageUrl = imageUrl;
            return this;
        }
        
        public UserProfileBuilder status(UserStatus status) {
            this.status = status;
            return this;
        }
        
        public UserProfileBuilder emailVerified(boolean emailVerified) {
            this.emailVerified = emailVerified;
            return this;
        }
        
        public UserProfileBuilder provider(String provider) {
            this.provider = provider;
            return this;
        }
        
        public UserProfileBuilder tenantId(String tenantId) {
            this.tenantId = tenantId;
            return this;
        }
        
        public UserProfileBuilder tenantName(String tenantName) {
            this.tenantName = tenantName;
            return this;
        }
        
        public UserProfileBuilder roles(List<String> roles) {
            this.roles = roles;
            return this;
        }
        
        public UserProfileBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }
        
        public UserProfileBuilder updatedAt(LocalDateTime updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }
        
        public UserProfile build() {
            UserProfile profile = new UserProfile();
            profile.id = this.id;
            profile.email = this.email;
            profile.name = this.name;
            profile.imageUrl = this.imageUrl;
            profile.status = this.status;
            profile.emailVerified = this.emailVerified;
            profile.provider = this.provider;
            profile.tenantId = this.tenantId;
            profile.tenantName = this.tenantName;
            profile.roles = this.roles;
            profile.createdAt = this.createdAt;
            profile.updatedAt = this.updatedAt;
            return profile;
        }
    }
    
    public static UserProfileBuilder builder() {
        return new UserProfileBuilder();
    }
    
    public String getName() {
        return name;
    }
    
    public String getImageUrl() {
        return imageUrl;
    }
    
    public static UserProfile fromUser(com.ecommerce.model.entity.User user) {
        return UserProfile.builder()
                .id(user.getId())
                .email(user.getEmail())
                .name(user.getName())
                .imageUrl(user.getImageUrl())
                .status(user.getStatus())
                .emailVerified(user.isEmailVerified())
                .provider(user.getProvider())
                .tenantId(user.getTenant() != null ? user.getTenant().getId().toString() : null)
                .tenantName(user.getTenant() != null ? user.getTenant().getName() : null)
                .roles(user.getRoles().stream()
                        .map(role -> role.getName())
                        .toList())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
