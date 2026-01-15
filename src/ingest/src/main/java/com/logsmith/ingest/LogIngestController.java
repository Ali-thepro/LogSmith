package com.logsmith.ingest;

import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/ingest")
public class LogIngestController {
    private final KafkaTemplate<String, String> kafkaTemplate;

    public LogIngestController(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public void ingestJsonLogs(@RequestBody List<Map<String, Object>> logEntries) {
        for (Map<String, Object> entry : logEntries) {
            String logData = (String) entry.get("log");
            System.out.println("JSON Log received: " + logData);
            kafkaTemplate.send("logs.raw", logData);
        }
    }

    // Handle plain text logs
    @PostMapping(consumes = MediaType.TEXT_PLAIN_VALUE)
    public void ingestTextLog(@RequestBody String logEntry) {
        System.out.println("Text Log received: " + logEntry);
        kafkaTemplate.send("logs.raw", logEntry);
    }

}

