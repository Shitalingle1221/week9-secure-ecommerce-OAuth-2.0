package com.ecommerce.model.enums;

public enum Permission {
    // User Management
    USER_READ,
    USER_WRITE,
    USER_DELETE,
    USER_UPDATE,
    
    // Role Management
    ROLE_READ,
    ROLE_WRITE,
    ROLE_DELETE,
    ROLE_UPDATE,
    ROLE_ASSIGNMENT,
    ROLE_REMOVAL,
    
    // Tenant Management
    TENANT_READ,
    TENANT_WRITE,
    TENANT_DELETE,
    TENANT_UPDATE,
    
    // Product Management
    PRODUCT_READ,
    PRODUCT_WRITE,
    PRODUCT_DELETE,
    PRODUCT_UPDATE,
    
    // Order Management
    ORDER_READ,
    ORDER_WRITE,
    ORDER_DELETE,
    ORDER_UPDATE,
    
    // Inventory Management
    INVENTORY_READ,
    INVENTORY_WRITE,
    INVENTORY_DELETE,
    INVENTORY_UPDATE,
    
    // Customer Management
    CUSTOMER_READ,
    CUSTOMER_WRITE,
    CUSTOMER_DELETE,
    CUSTOMER_UPDATE,
    
    // Financial Operations
    PAYMENT_READ,
    PAYMENT_WRITE,
    PAYMENT_PROCESS,
    REFUND_PROCESS,
    
    // Reporting and Analytics
    REPORT_READ,
    REPORT_GENERATE,
    ANALYTICS_VIEW,
    
    // System Administration
    SYSTEM_CONFIG,
    AUDIT_READ,
    BACKUP_CREATE,
    BACKUP_RESTORE,
    
    // Security Operations
    SECURITY_CONFIG,
    SECURITY_MONITOR,
    ACCESS_CONTROL,
    
    // API Access
    API_ACCESS,
    API_ADMIN,
    
    // General Permissions
    DASHBOARD_VIEW,
    NOTIFICATIONS_MANAGE,
    SETTINGS_READ,
    SETTINGS_WRITE;
    
    public PermissionCategory getCategory() {
        if (this.name().startsWith("USER_") || this.name().startsWith("ROLE_") || this.name().startsWith("TENANT_")) {
            return PermissionCategory.USER_MANAGEMENT;
        } else if (this.name().startsWith("PRODUCT_")) {
            return PermissionCategory.PRODUCT_MANAGEMENT;
        } else if (this.name().startsWith("ORDER_")) {
            return PermissionCategory.ORDER_MANAGEMENT;
        } else if (this.name().startsWith("INVENTORY_")) {
            return PermissionCategory.INVENTORY_MANAGEMENT;
        } else if (this.name().startsWith("CUSTOMER_")) {
            return PermissionCategory.CUSTOMER_MANAGEMENT;
        } else if (this.name().startsWith("PAYMENT_") || this.name().startsWith("REFUND_")) {
            return PermissionCategory.FINANCIAL_OPERATIONS;
        } else if (this.name().startsWith("REPORT_") || this.name().startsWith("ANALYTICS_")) {
            return PermissionCategory.REPORTING;
        } else if (this.name().startsWith("SYSTEM_") || this.name().startsWith("AUDIT_") || this.name().startsWith("BACKUP_") || this.name().startsWith("SECURITY_")) {
            return PermissionCategory.SYSTEM_ADMINISTRATION;
        } else if (this.name().startsWith("API_")) {
            return PermissionCategory.API_ACCESS;
        } else {
            return PermissionCategory.OTHER;
        }
    }
    
    public enum PermissionCategory {
        USER_MANAGEMENT,
        PRODUCT_MANAGEMENT,
        ORDER_MANAGEMENT,
        INVENTORY_MANAGEMENT,
        CUSTOMER_MANAGEMENT,
        FINANCIAL_OPERATIONS,
        REPORTING,
        SYSTEM_ADMINISTRATION,
        API_ACCESS,
        OTHER
    }
}
