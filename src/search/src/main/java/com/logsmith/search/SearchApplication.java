package com.logsmith.search;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.logsmith.search.config.RetrievalClientProperties;
import com.logsmith.search.config.SearchProperties;

@SpringBootApplication
// Enable both search and retrieval config bindings so restore:{jobId}
// targets can resolve via retrieval-service base URL configuration.
@EnableConfigurationProperties({SearchProperties.class, RetrievalClientProperties.class})
public class SearchApplication {

    public static void main(String[] args) {
        SpringApplication.run(SearchApplication.class, args);
    }
}
