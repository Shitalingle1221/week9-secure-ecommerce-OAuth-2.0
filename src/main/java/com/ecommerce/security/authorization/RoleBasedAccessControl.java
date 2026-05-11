package com.ecommerce.security.authorization;

import com.ecommerce.model.enums.Permission;
import com.ecommerce.security.multitenancy.TenantContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Slf4j
public class RoleBasedAccessControl {

    private static final Logger log = LoggerFactory.getLogger(RoleBasedAccessControl.class);

    // Role definitions
    public static final String ROLE_ADMIN = "ROLE_ADMIN";
    public static final String ROLE_VENDOR = "ROLE_VENDOR";
    public static final String ROLE_CUSTOMER = "ROLE_CUSTOMER";
    public static final String ROLE_MANAGER = "ROLE_MANAGER";
    public static final String ROLE_USER = "ROLE_USER";

    /**
     * Check if current user has admin role
     */
    public boolean hasAdminRole() {
        return hasRole(ROLE_ADMIN);
    }

    /**
     * Check if current user has vendor role
     */
    public boolean hasVendorRole() {
        return hasRole(ROLE_VENDOR);
    }

    /**
     * Check if current user has customer role
     */
    public boolean hasCustomerRole() {
        return hasRole(ROLE_CUSTOMER);
    }

    /**
     * Check if current user has manager role
     */
    public boolean hasManagerRole() {
        return hasRole(ROLE_MANAGER);
    }

    /**
     * Check if current user has any of the specified roles
     */
    public boolean hasAnyRole(String... roles) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        Set<String> userRoles = authorities.stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        for (String role : roles) {
            if (userRoles.contains(role)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Check if current user has all specified roles
     */
    public boolean hasAllRoles(String... roles) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        Set<String> userRoles = authorities.stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        for (String role : roles) {
            if (!userRoles.contains(role)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Check if current user has specific role
     */
    public boolean hasRole(String role) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals(role));
    }

    /**
     * Check if current user has specific permission
     */
    public boolean hasPermission(Permission permission) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        // Admin has all permissions
        if (hasAdminRole()) {
            log.debug("Admin user granted permission: {}", permission);
            return true;
        }

        // Check specific role permissions
        return switch (permission.getCategory()) {
            case USER_MANAGEMENT -> checkUserManagementPermission(permission);
            case PRODUCT_MANAGEMENT -> checkProductManagementPermission(permission);
            case ORDER_MANAGEMENT -> checkOrderManagementPermission(permission);
            case INVENTORY_MANAGEMENT -> checkInventoryManagementPermission(permission);
            case CUSTOMER_MANAGEMENT -> checkCustomerManagementPermission(permission);
            case FINANCIAL_OPERATIONS -> checkFinancialOperationsPermission(permission);
            case REPORTING -> checkReportingPermission(permission);
            case SYSTEM_ADMINISTRATION -> checkSystemAdministrationPermission(permission);
            case API_ACCESS -> checkApiAccessPermission(permission);
            default -> false;
        };
    }

    /**
     * Check if user can access tenant-specific resource
     */
    public boolean canAccessTenant(String tenantId) {
        // Admin can access any tenant
        if (hasAdminRole()) {
            return true;
        }

        // Manager can access their own tenant
        if (hasManagerRole()) {
            String currentTenant = TenantContext.getCurrentTenant();
            return tenantId.equals(currentTenant);
        }

        // Vendor can access their assigned tenant
        if (hasVendorRole()) {
            String currentTenant = TenantContext.getCurrentTenant();
            return tenantId.equals(currentTenant);
        }

        // Customer can only access their own tenant
        if (hasCustomerRole()) {
            String currentTenant = TenantContext.getCurrentTenant();
            return tenantId.equals(currentTenant);
        }

        return false;
    }

    /**
     * Check if user can perform action on resource
     */
    public boolean canPerformAction(String resource, String action) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        String username = authentication.getName();
        log.debug("Checking permission for user {} on resource {} with action {}", 
                username, resource, action);

        // Admin can do anything
        if (hasAdminRole()) {
            return true;
        }

        // Check role-based permissions
        return switch (resource) {
            case "user" -> checkUserActionPermission(action);
            case "product" -> checkProductActionPermission(action);
            case "order" -> checkOrderActionPermission(action);
            case "inventory" -> checkInventoryActionPermission(action);
            case "customer" -> checkCustomerActionPermission(action);
            case "report" -> checkReportActionPermission(action);
            default -> false;
        };
    }

    private boolean checkUserManagementPermission(Permission permission) {
        return switch (permission) {
            case USER_READ -> hasAnyRole(ROLE_ADMIN, ROLE_MANAGER);
            case USER_WRITE -> hasAnyRole(ROLE_ADMIN, ROLE_MANAGER);
            case USER_UPDATE -> hasAnyRole(ROLE_ADMIN, ROLE_MANAGER);
            case USER_DELETE -> hasRole(ROLE_ADMIN);
            case ROLE_ASSIGNMENT -> hasAnyRole(ROLE_ADMIN, ROLE_MANAGER);
            case ROLE_REMOVAL -> hasAnyRole(ROLE_ADMIN, ROLE_MANAGER);
            default -> false;
        };
    }

    private boolean checkProductManagementPermission(Permission permission) {
        return switch (permission) {
            case PRODUCT_READ -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER, ROLE_CUSTOMER);
            case PRODUCT_WRITE -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case PRODUCT_UPDATE -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case PRODUCT_DELETE -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            default -> false;
        };
    }

    private boolean checkOrderManagementPermission(Permission permission) {
        return switch (permission) {
            case ORDER_READ -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER, ROLE_CUSTOMER);
            case ORDER_WRITE -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER, ROLE_CUSTOMER);
            case ORDER_UPDATE -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case ORDER_DELETE -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            default -> false;
        };
    }

    private boolean checkInventoryManagementPermission(Permission permission) {
        return switch (permission) {
            case INVENTORY_READ -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case INVENTORY_WRITE -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case INVENTORY_UPDATE -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case INVENTORY_DELETE -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            default -> false;
        };
    }

    private boolean checkCustomerManagementPermission(Permission permission) {
        return switch (permission) {
            case CUSTOMER_READ -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case CUSTOMER_WRITE -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case CUSTOMER_UPDATE -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case CUSTOMER_DELETE -> hasAnyRole(ROLE_ADMIN, ROLE_MANAGER);
            default -> false;
        };
    }

    private boolean checkFinancialOperationsPermission(Permission permission) {
        return switch (permission) {
            case PAYMENT_READ -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case PAYMENT_WRITE -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case PAYMENT_PROCESS -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case REFUND_PROCESS -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            default -> false;
        };
    }

    private boolean checkReportingPermission(Permission permission) {
        return switch (permission) {
            case REPORT_READ -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER, ROLE_CUSTOMER);
            case REPORT_GENERATE -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case ANALYTICS_VIEW -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            default -> false;
        };
    }

    private boolean checkSystemAdministrationPermission(Permission permission) {
        return switch (permission) {
            case SYSTEM_CONFIG -> hasRole(ROLE_ADMIN);
            case AUDIT_READ -> hasAnyRole(ROLE_ADMIN, ROLE_MANAGER);
            case BACKUP_CREATE -> hasAnyRole(ROLE_ADMIN, ROLE_MANAGER);
            case BACKUP_RESTORE -> hasRole(ROLE_ADMIN);
            case SECURITY_CONFIG -> hasRole(ROLE_ADMIN);
            case SECURITY_MONITOR -> hasAnyRole(ROLE_ADMIN, ROLE_MANAGER);
            default -> false;
        };
    }

    private boolean checkApiAccessPermission(Permission permission) {
        return switch (permission) {
            case API_ACCESS -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER, ROLE_CUSTOMER);
            case API_ADMIN -> hasRole(ROLE_ADMIN);
            default -> false;
        };
    }

    private boolean checkUserActionPermission(String action) {
        return switch (action) {
            case "read", "view" -> hasAnyRole(ROLE_ADMIN, ROLE_MANAGER);
            case "create", "write" -> hasAnyRole(ROLE_ADMIN, ROLE_MANAGER);
            case "update", "edit" -> hasAnyRole(ROLE_ADMIN, ROLE_MANAGER);
            case "delete", "remove" -> hasRole(ROLE_ADMIN);
            case "lock" -> hasAnyRole(ROLE_ADMIN, ROLE_MANAGER);
            case "unlock" -> hasAnyRole(ROLE_ADMIN, ROLE_MANAGER);
            case "assign_role" -> hasAnyRole(ROLE_ADMIN, ROLE_MANAGER);
            default -> false;
        };
    }

    private boolean checkProductActionPermission(String action) {
        return switch (action) {
            case "read", "view", "search" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER, ROLE_CUSTOMER);
            case "create", "write", "add" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case "update", "edit", "modify" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case "delete", "remove" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            default -> false;
        };
    }

    private boolean checkOrderActionPermission(String action) {
        return switch (action) {
            case "read", "view" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER, ROLE_CUSTOMER);
            case "create", "write" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER, ROLE_CUSTOMER);
            case "update", "edit" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case "delete", "cancel" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER, ROLE_CUSTOMER);
            case "process" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case "refund" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            default -> false;
        };
    }

    private boolean checkInventoryActionPermission(String action) {
        return switch (action) {
            case "read", "view" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case "create", "write", "add" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case "update", "edit", "modify" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case "delete", "remove" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            default -> false;
        };
    }

    private boolean checkCustomerActionPermission(String action) {
        return switch (action) {
            case "read", "view" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case "create", "write", "add" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case "update", "edit" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case "delete", "remove" -> hasAnyRole(ROLE_ADMIN, ROLE_MANAGER);
            default -> false;
        };
    }

    private boolean checkReportActionPermission(String action) {
        return switch (action) {
            case "read", "view" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER, ROLE_CUSTOMER);
            case "generate", "create" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            case "export" -> hasAnyRole(ROLE_ADMIN, ROLE_VENDOR, ROLE_MANAGER);
            default -> false;
        };
    }

    /**
     * Get current user's roles
     */
    public Set<String> getCurrentUserRoles() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Set.of();
        }

        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
    }

    /**
     * Get current user's permissions based on role
     */
    public Set<Permission> getCurrentUserPermissions() {
        Set<String> roles = getCurrentUserRoles();
        Set<Permission> permissions = new java.util.HashSet<>();

        if (roles.contains(ROLE_ADMIN)) {
            // Admin has all permissions
            permissions.addAll(java.util.EnumSet.allOf(Permission.class));
        } else {
            // Add permissions based on roles
            for (String role : roles) {
                permissions.addAll(getPermissionsForRole(role));
            }
        }

        return permissions;
    }

    private Set<Permission> getPermissionsForRole(String role) {
        return switch (role) {
            case ROLE_VENDOR -> Set.of(
                    Permission.PRODUCT_READ, Permission.PRODUCT_WRITE, Permission.PRODUCT_UPDATE, Permission.PRODUCT_DELETE,
                    Permission.ORDER_READ, Permission.ORDER_WRITE, Permission.ORDER_UPDATE, Permission.ORDER_DELETE,
                    Permission.INVENTORY_READ, Permission.INVENTORY_WRITE, Permission.INVENTORY_UPDATE, Permission.INVENTORY_DELETE,
                    Permission.PAYMENT_READ, Permission.PAYMENT_WRITE, Permission.PAYMENT_PROCESS,
                    Permission.REPORT_READ, Permission.REPORT_GENERATE,
                    Permission.API_ACCESS
            );
            case ROLE_MANAGER -> Set.of(
                    Permission.USER_READ, Permission.USER_WRITE, Permission.USER_UPDATE,
                    Permission.ROLE_ASSIGNMENT, Permission.ROLE_REMOVAL,
                    Permission.PRODUCT_READ, Permission.PRODUCT_WRITE, Permission.PRODUCT_UPDATE,
                    Permission.ORDER_READ, Permission.ORDER_WRITE, Permission.ORDER_UPDATE,
                    Permission.INVENTORY_READ, Permission.INVENTORY_WRITE, Permission.INVENTORY_UPDATE,
                    Permission.CUSTOMER_READ, Permission.CUSTOMER_WRITE, Permission.CUSTOMER_UPDATE,
                    Permission.REPORT_READ, Permission.REPORT_GENERATE, Permission.ANALYTICS_VIEW,
                    Permission.AUDIT_READ, Permission.SECURITY_MONITOR,
                    Permission.API_ACCESS
            );
            case ROLE_CUSTOMER -> Set.of(
                    Permission.PRODUCT_READ,
                    Permission.ORDER_READ, Permission.ORDER_WRITE, Permission.ORDER_UPDATE, Permission.ORDER_DELETE,
                    Permission.REPORT_READ,
                    Permission.API_ACCESS,
                    Permission.DASHBOARD_VIEW
            );
            case ROLE_USER -> Set.of(
                    Permission.PRODUCT_READ,
                    Permission.ORDER_READ, Permission.ORDER_WRITE,
                    Permission.REPORT_READ,
                    Permission.API_ACCESS,
                    Permission.DASHBOARD_VIEW
            );
            default -> Set.of();
        };
    }
}
