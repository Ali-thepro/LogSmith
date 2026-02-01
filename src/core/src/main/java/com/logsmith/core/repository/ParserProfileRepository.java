package com.logsmith.core.repository;

import com.logsmith.core.entity.ParserProfile;
import com.logsmith.core.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ParserProfileRepository extends JpaRepository<ParserProfile, UUID> {

    List<ParserProfile> findByTenant(Tenant tenant);

    Optional<ParserProfile> findByIdAndTenant(UUID id, Tenant tenant);

    boolean existsByNameAndTenant(String name, Tenant tenant);
}
