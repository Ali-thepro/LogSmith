package com.logsmith.shared.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@ConditionalOnClass(name = "org.opensearch.client.RestClient")
@ConditionalOnProperty(name = "opensearch.enabled", havingValue = "true", matchIfMissing = true)
@Import(OpenSearchConfig.class)
public class OpenSearchAutoConfiguration {
}
