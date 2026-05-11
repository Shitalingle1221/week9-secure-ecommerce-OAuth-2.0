package com.ecommerce.controller;

import com.ecommerce.model.dto.UserProfile;
import com.ecommerce.security.audit.Auditable;
import com.ecommerce.security.audit.SecurityEvent;
import com.ecommerce.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Slf4j
public class UserController {

    private final UserService userService;

    @GetMapping("/profile")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'MANAGER')")
    public ResponseEntity<UserProfile> getUserProfile(Authentication authentication) {
        String email = authentication.getName();
        UserProfile userProfile = userService.getUserProfile(email);
        return ResponseEntity.ok(userProfile);
    }

    @PutMapping("/profile")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'MANAGER')")
    @Auditable(eventType = SecurityEvent.EventType.DATA_MODIFICATION)
    public ResponseEntity<UserProfile> updateUserProfile(
            @Valid @RequestBody UserProfile userProfile,
            Authentication authentication) {
        String email = authentication.getName();
        UserProfile updatedProfile = userService.updateUserProfile(email, userProfile);
        return ResponseEntity.ok(updatedProfile);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<List<UserProfile>> getAllUsers() {
        List<UserProfile> users = userService.getAllUsers();
        return ResponseEntity.ok(users);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER') or @userService.isCurrentUser(#id, authentication.name)")
    public ResponseEntity<UserProfile> getUserById(@PathVariable Long id) {

        UserProfile userProfile = UserProfile.fromUser(userService.getUserById(id));

        return ResponseEntity.ok(userProfile);
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Auditable(eventType = SecurityEvent.EventType.ACCOUNT_LOCKED)
    public ResponseEntity<UserProfile> updateUserStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> statusUpdate) {
        String status = statusUpdate.get("status");
        UserProfile userProfile = userService.updateUserStatus(id, status);
        return ResponseEntity.ok(userProfile);
    }

    @PostMapping("/{id}/lock")
    @PreAuthorize("hasRole('ADMIN')")
    @Auditable(eventType = SecurityEvent.EventType.ACCOUNT_LOCKED)
    public ResponseEntity<Map<String, String>> lockUser(@PathVariable Long id) {
        userService.lockUser(id);
        return ResponseEntity.ok(Map.of("message", "User locked successfully"));
    }

    @PostMapping("/{id}/unlock")
    @PreAuthorize("hasRole('ADMIN')")
    @Auditable(eventType = SecurityEvent.EventType.ACCOUNT_UNLOCKED)
    public ResponseEntity<Map<String, String>> unlockUser(@PathVariable Long id) {
        userService.unlockUser(id);
        return ResponseEntity.ok(Map.of("message", "User unlocked successfully"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Auditable(eventType = SecurityEvent.EventType.USER_DELETE)
    public ResponseEntity<Map<String, String>> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok(Map.of("message", "User deleted successfully"));
    }

    @PostMapping("/{id}/roles")
    @PreAuthorize("hasRole('ADMIN')")
    @Auditable(eventType = SecurityEvent.EventType.ROLE_ASSIGNMENT)
    public ResponseEntity<Map<String, String>> assignRole(
            @PathVariable Long id,
            @RequestBody Map<String, String> roleRequest) {
        String roleName = roleRequest.get("roleName");
        userService.assignRole(id, roleName);
        return ResponseEntity.ok(Map.of("message", "Role assigned successfully"));
    }

    @DeleteMapping("/{id}/roles/{roleName}")
    @PreAuthorize("hasRole('ADMIN')")
    @Auditable(eventType = SecurityEvent.EventType.ROLE_REMOVAL)
    public ResponseEntity<Map<String, String>> removeRole(
            @PathVariable Long id,
            @PathVariable String roleName) {
        userService.removeRole(id, roleName);
        return ResponseEntity.ok(Map.of("message", "Role removed successfully"));
    }

    @GetMapping("/tenant/{tenantId}")
    @PreAuthorize("hasRole('ADMIN') or @userService.isTenantManager(#tenantId, authentication.name)")
    public ResponseEntity<List<UserProfile>> getUsersByTenant(@PathVariable Long tenantId) {
        List<UserProfile> users = userService.getUsersByTenant(tenantId);
        return ResponseEntity.ok(users);
    }

    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<List<UserProfile>> searchUsers(
            @RequestParam String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        List<UserProfile> users = userService.searchUsers(query, page, size);
        return ResponseEntity.ok(users);
    }
}
