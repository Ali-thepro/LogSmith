package com.logsmith.retrieval.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RetrievalWorkerScheduler {

    private final RetrievalWorker retrievalWorker;

    @Scheduled(fixedDelayString = "${retrieval.worker.poll-interval-ms:5000}")
    public void pollQueue() {
        retrievalWorker.processNextJob();
    }
}
