package com.logsmith.normaliser.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.logsmith.normaliser.client.ParserProfileClient;
import com.logsmith.parser.dto.ParserProfileDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
public class CachedProfileService {

    private final ParserProfileClient profileClient;
    private final Cache<UUID, ParserProfileDto> cache;

    public CachedProfileService(
            ParserProfileClient profileClient,
            @Value("${logsmith.normaliser.profile-cache-ttl-seconds:60}") long ttl,
            @Value("${logsmith.normaliser.profile-cache-max-size:200}") int maxSize) {
        this.profileClient = profileClient;
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofSeconds(ttl))
                .maximumSize(maxSize)
                .build();
    }

    public Optional<ParserProfileDto> getProfile(UUID profileId) {
        try {
            return Optional.ofNullable(cache.get(profileId, id -> profileClient.getProfile(id)));
        } catch (Exception e) {
            log.error("Failed to fetch profile {}: {}", profileId, e.getMessage());
            return Optional.empty();
        }
    }
}
