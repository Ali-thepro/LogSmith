package com.logsmith.core.repository;

import com.logsmith.core.entity.ParserProfile;
import com.logsmith.core.entity.ParserProfileHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ParserProfileHistoryRepository extends JpaRepository<ParserProfileHistory, UUID> {

    List<ParserProfileHistory> findByParserProfileOrderByVersionDesc(ParserProfile parserProfile);

    Optional<ParserProfileHistory> findByParserProfileAndVersion(ParserProfile parserProfile, Integer version);
}
