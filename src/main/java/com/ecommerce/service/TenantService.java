package com.ecommerce.service;

import com.ecommerce.model.entity.Tenant;
import com.ecommerce.model.entity.User;
import com.ecommerce.repository.TenantRepository;
import com.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class TenantService {

    private final TenantRepository tenantRepository;
    private static final Logger log = LoggerFactory.getLogger(TenantService.class);
    private final UserRepository userRepository;

    // ================= BASIC =================

    public List<Tenant> getAllTenants() {
        return tenantRepository.findAll();
    }

    public Tenant getTenantById(Long id) {
        return tenantRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Tenant not found: " + id));
    }

    public Tenant createTenant(Tenant tenant) {
        if (tenantRepository.existsByName(tenant.getName())) {
            throw new RuntimeException("Tenant exists: " + tenant.getName());
        }
        return tenantRepository.save(tenant);
    }

    public void deleteTenant(Long id) {
        long count = userRepository.countByTenantId(id);
        if (count > 0) {
            throw new RuntimeException("Cannot delete tenant with users");
        }
        tenantRepository.deleteById(id);
    }

    // ================= USERS =================

    public void addUserToTenant(Long tenantId, Long userId) {
        Tenant tenant = getTenantById(tenantId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (userRepository.countByTenantId(tenantId) >= tenant.getMaxUsers()) {
            throw new RuntimeException("Tenant user limit reached");
        }

        user.setTenant(tenant);
    }

    public void removeUserFromTenant(Long tenantId, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getTenant() == null || !user.getTenant().getId().equals(tenantId)) {
            throw new RuntimeException("User not in tenant");
        }

        user.setTenant(null);
    }

    // ================= STATS =================

    public Map<String, Object> getTenantStats(Long id) {
        Tenant tenant = getTenantById(id);

        long totalUsers = userRepository.countByTenantId(id);
        long activeUsers = userRepository.countActiveUsersByTenant(id);

        Map<String, Object> stats = new HashMap<>();
        stats.put("tenant", tenant.getName());
        stats.put("totalUsers", totalUsers);
        stats.put("activeUsers", activeUsers);
        stats.put("maxUsers", tenant.getMaxUsers());

        return stats;
    }
    
    public String createTenantBackup(Long id) {

        Tenant tenant = getTenantById(id);

        // Simulated backup path (replace with real logic later)
        String backupPath = "/backups/tenant_" 
                + tenant.getName() + "_" 
                + System.currentTimeMillis() + ".sql";

        log.info("Creating backup for tenant {} at {}", tenant.getName(), backupPath);

        // TODO: Implement actual DB backup logic

        return backupPath;
    }
    
    public void restoreTenantBackup(Long id, String backupPath) {

        Tenant tenant = getTenantById(id);

        if (backupPath == null || backupPath.isBlank()) {
            throw new RuntimeException("Backup path is required");
        }

        log.info("Restoring backup for tenant {} from {}", tenant.getName(), backupPath);

        // TODO: Implement real restore logic
        // Example:
        // 1. Validate file exists
        // 2. Run DB restore script
        // 3. Re-sync tenant data
    }
}