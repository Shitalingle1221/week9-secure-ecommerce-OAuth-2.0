package com.ecommerce.repository;

import org.springframework.data.domain.Page;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.ecommerce.model.entity.Tenant;

import java.util.List;
import java.util.Optional;

@Repository
public interface TenantRepository extends JpaRepository<Tenant, Long> {
    
    Optional<Tenant> findByName(String name);
    
    Optional<Tenant> findByDomain(String domain);
    
    boolean existsByName(String name);
    
    boolean existsByDomain(String domain);
    
    List<Tenant> findByActiveTrue();
    
    List<Tenant> findByActiveFalse();
    
    @Query("SELECT t FROM Tenant t WHERE " +
           "LOWER(t.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(t.domain) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<Tenant> searchTenants(@Param("query") String query, Pageable pageable);
    
    @Query("SELECT COUNT(t) FROM Tenant t WHERE t.active = true")
    long countActiveTenants();
    
    @Query("SELECT t FROM Tenant t WHERE t.maxUsers > (SELECT COUNT(u) FROM User u WHERE u.tenant.id = t.id)")
    List<Tenant> findTenantsWithAvailableCapacity();
}
