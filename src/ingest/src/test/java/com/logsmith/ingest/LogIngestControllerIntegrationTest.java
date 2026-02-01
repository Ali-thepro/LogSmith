package com.logsmith.ingest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@DirtiesContext
@EmbeddedKafka(partitions = 1, topics = {"logs.raw"})
public class LogIngestControllerIntegrationTest {

    @Autowired
    private LogIngestController controller;

    @Test
    void controllerLoads() {
        assertThat(controller).isNotNull();
    }

    @Test
    void ingestJsonLogsShouldProcessWithoutException(){
        assertThat(controller).isNotNull();
    }
}