package com.logsmith.ingest;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.fasterxml.jackson.databind.ObjectMapper;


import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/ingest")
public class LogIngestController {
    private final KafkaTemplate<String, LogWrapper> kafkaTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public LogIngestController(KafkaTemplate<String, LogWrapper> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public void ingestJsonLogs(@RequestBody List<Map<String, Object>> logEntries) throws JsonProcessingException {
        for (Map<String, Object> entry : logEntries) {
            String logData = (String) entry.get("log");
            LogWrapper log = new LogWrapper("admin",logData);

            System.out.println("JSON Log received: " + log);
            kafkaTemplate.send("logs.raw", log);
        }
    }

    // Handle plain text logs
    @PostMapping(consumes = MediaType.TEXT_PLAIN_VALUE)
    public void ingestTextLog(@RequestBody String logEntry) throws JsonProcessingException {
        System.out.println("Text Log received: " + logEntry);
        LogWrapper log = new LogWrapper("admin",logEntry);

        System.out.println("Text Log received: " + log);
        kafkaTemplate.send("logs.raw", log);
    }

}

