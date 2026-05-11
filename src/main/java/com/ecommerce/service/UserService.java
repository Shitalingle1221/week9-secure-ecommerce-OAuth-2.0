package com.ecommerce.service;

import com.ecommerce.model.dto.UserProfile;
import com.ecommerce.model.entity.Role;
import com.ecommerce.model.entity.User;
import com.ecommerce.model.enums.UserStatus;
import com.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RoleService roleService;

    // ================= AUTH =================

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));

        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getPassword(),
                user.isEnabled(),
                user.isAccountNonExpired(),
                user.isCredentialsNonExpired(),
                user.isAccountNonLocked(),
                user.getAuthorities()
        );
    }

    // ================= BASIC =================

    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
    }

    public List<UserProfile> getAllUsers() {
        return userRepository.findAll().stream()
                .map(UserProfile::fromUser)
                .collect(Collectors.toList());
    }

    public List<UserProfile> getUsersByTenant(Long tenantId) {
        return userRepository.findByTenantId(tenantId).stream()
                .map(UserProfile::fromUser)
                .collect(Collectors.toList());
    }

    public List<UserProfile> searchUsers(String query, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return userRepository.searchUsers(query, pageable).stream()
                .map(UserProfile::fromUser)
                .collect(Collectors.toList());
    }

    // ================= CREATE / UPDATE =================

    public User createUser(User user) {
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Email already exists: " + user.getEmail());
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setStatus(UserStatus.ACTIVE);
        user.setEnabled(true);
        user.setEmailVerified(false);

        return userRepository.save(user);
    }

    public User save(User user) {
        if (user.getPassword() != null && !user.getPassword().startsWith("$2")) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        }
        return userRepository.save(user);
    }

    // ================= ROLE =================

    public void assignRole(Long userId, String roleName) {
        User user = getUserById(userId);
        Role role = roleService.findByName(roleName)
                .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));

        if (!user.getRoles().contains(role)) {
            user.getRoles().add(role);
        }
    }

    public void removeRole(Long userId, String roleName) {
        User user = getUserById(userId);
        Role role = roleService.findByName(roleName)
                .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));

        user.getRoles().remove(role);
    }

    // ================= SECURITY =================

    public void lockUser(Long id) {
        User user = getUserById(id);
        user.setAccountNonLocked(false);
        user.setStatus(UserStatus.LOCKED);
    }

    public void unlockUser(Long id) {
        User user = getUserById(id);
        user.setAccountNonLocked(true);
        user.setStatus(UserStatus.ACTIVE);
    }

    public void deleteUser(Long id) {
        User user = getUserById(id);
        user.setStatus(UserStatus.DELETED);
        user.setEnabled(false);
    }

    public void verifyEmail(String email) {
        User user = findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found: " + email));
        user.setEmailVerified(true);
    }

    public void changePassword(String email, String oldPassword, String newPassword) {
        User user = findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found: " + email));

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new RuntimeException("Invalid current password");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
    }

    public void resetPassword(String email, String newPassword) {
        User user = findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found: " + email));

        user.setPassword(passwordEncoder.encode(newPassword));
    }
    public UserProfile getUserProfile(String email) {
        return findByEmail(email)
                .map(UserProfile::fromUser)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
    public UserProfile updateUserProfile(String email, UserProfile profile) {

        User user = findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setName(profile.getName());
        user.setImageUrl(profile.getImageUrl());

        return UserProfile.fromUser(userRepository.save(user));
    }
    public UserProfile updateUserStatus(Long id, String status) {

        User user = getUserById(id);

        user.setStatus(UserStatus.valueOf(status.toUpperCase()));

        return UserProfile.fromUser(userRepository.save(user));
    }
    public boolean isCurrentUser(Long userId, String email) {
        User user = userRepository.findById(userId).orElse(null);
        return user != null && user.getEmail().equals(email);
    }
}