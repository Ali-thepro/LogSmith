package com.logsmith.core.repository;

import com.logsmith.core.entity.LogService;
import com.logsmith.core.entity.ParserProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ParserProfileRepository extends JpaRepository<ParserProfile, UUID> {

    List<ParserProfile> findByLogService(LogService logService);

    List<ParserProfile> findByLogServiceIn(List<LogService> logServices);

    Optional<ParserProfile> findByIdAndLogService(UUID id, LogService logService);

    boolean existsByNameAndLogService(String name, LogService logService);

    /**
     * Check if a log service already has at least one parser profile.
     * Used to enforce the rule that each log service may only have a single profile.
     */
    boolean existsByLogService(LogService logService);
}
