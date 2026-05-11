package com.ecommerce.controller;
import com.ecommerce.model.entity.Tenant;
import com.ecommerce.security.audit.Auditable;
import com.ecommerce.security.audit.SecurityEvent;
import com.ecommerce.service.TenantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/tenants")
@RequiredArgsConstructor
@Slf4j
public class TenantController {

    private final TenantService tenantService;
    private static final Logger log = LoggerFactory.getLogger(TenantController.class);

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Auditable(eventType = SecurityEvent.EventType.TENANT_CREATE)
    public ResponseEntity<Tenant> createTenant(@Valid @RequestBody Tenant tenant) {
        log.info("Creating tenant: {}", tenant.getName());
        return ResponseEntity.ok(tenantService.createTenant(tenant));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @tenantService.isTenantMember(#id, authentication.name)")
    public ResponseEntity<Tenant> getTenantById(@PathVariable Long id) {
        return ResponseEntity.ok(tenantService.getTenantById(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Auditable(eventType = SecurityEvent.EventType.TENANT_DELETE)
    public ResponseEntity<Map<String, String>> deleteTenant(@PathVariable Long id) {
        tenantService.deleteTenant(id);
        return ResponseEntity.ok(Map.of("message", "Tenant deleted"));
    }

    @PostMapping("/{id}/backup")
    @PreAuthorize("hasRole('ADMIN') or @tenantService.isTenantManager(#id, authentication.name)")
    @Auditable(eventType = SecurityEvent.EventType.BACKUP_CREATE)
    public ResponseEntity<Map<String, String>> backup(@PathVariable Long id) {

        log.info("Creating backup for tenantId: {}", id);

        String path = tenantService.createTenantBackup(id);

        if (path == null) {
            throw new RuntimeException("Backup creation failed");
        }

        return ResponseEntity.ok(Map.of("backupPath", path));
    }

    @PostMapping("/{id}/restore")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> restore(
            @PathVariable Long id,
            @RequestBody Map<String, String> req) {

        String backupPath = req.get("backupPath");

        if (backupPath == null || backupPath.isBlank()) {
            throw new RuntimeException("Backup path required");
        }

        tenantService.restoreTenantBackup(id, backupPath);
        return ResponseEntity.ok(Map.of("message", "Restored"));
    }
}