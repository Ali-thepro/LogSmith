package com.logsmith.core.repository;

import com.logsmith.core.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PermissionRepository extends JpaRepository<Permission, UUID> {

    Optional<Permission> findByName(String name);

    List<Permission> findByCategory(String category);

    List<Permission> findAllByNameIn(Collection<String> names);

    boolean existsByName(String name);
}
