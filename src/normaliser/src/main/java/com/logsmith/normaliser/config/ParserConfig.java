package com.logsmith.normaliser.config;

import com.logsmith.parser.GrokParsingEngine;
import com.logsmith.parser.JsonParsingEngine;
import com.logsmith.parser.ParsingEngineFactory;
import com.logsmith.parser.redaction.RedactionEngine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class ParserConfig {

    @Bean
    GrokParsingEngine grokParsingEngine(JsonMapper jsonMapper) {
        return new GrokParsingEngine(jsonMapper);
    }

    @Bean
    JsonParsingEngine jsonParsingEngine(JsonMapper jsonMapper) {
        return new JsonParsingEngine(jsonMapper);
    }

    @Bean
    ParsingEngineFactory parsingEngineFactory(JsonParsingEngine jsonParsingEngine,
                                              GrokParsingEngine grokParsingEngine) {
        return new ParsingEngineFactory(jsonParsingEngine, grokParsingEngine);
    }

    @Bean
    RedactionEngine redactionEngine(JsonMapper jsonMapper) {
        return new RedactionEngine(jsonMapper);
    }
}
