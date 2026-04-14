package com.logsmith.search;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.logsmith.search.config.RetrievalClientProperties;
import com.logsmith.search.config.SearchProperties;
import com.logsmith.search.config.LiveTailProperties;

@SpringBootApplication

@EnableConfigurationProperties({SearchProperties.class, RetrievalClientProperties.class, LiveTailProperties.class})
public class SearchApplication {

    public static void main(String[] args) {
        SpringApplication.run(SearchApplication.class, args);
    }
}
