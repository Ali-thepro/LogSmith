package com.logsmith.retrieval.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RetrievalCleanupScheduler {

    private final RetrievalCleanupService retrievalCleanupService;

    @Scheduled(fixedDelayString = "${retrieval.cleanup.interval-ms:60000}")
    public void runCleanup() {
        retrievalCleanupService.runCleanupSweeps();
    }
}
