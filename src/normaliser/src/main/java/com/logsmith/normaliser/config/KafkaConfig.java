package com.logsmith.normaliser.config;

import com.logsmith.parser.model.LogWrapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;

@Configuration
public class KafkaConfig {

    @Value("${logsmith.normaliser.consumer-concurrency:3}")
    private int concurrency;

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, LogWrapper> kafkaListenerContainerFactory(
            ConsumerFactory<String, LogWrapper> consumerFactory) {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, LogWrapper>();
        factory.setConsumerFactory(consumerFactory);
        factory.setConcurrency(concurrency);
<<<<<<< HEAD
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);
=======
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL);
>>>>>>> 1f99071 (feat(normaliser): setup kafka consumer config (#30))
        return factory;
    }
}
