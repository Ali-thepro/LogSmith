package com.logsmith.core.parser;

import com.logsmith.core.entity.LogFormat;
import org.springframework.stereotype.Component;

@Component
public class ParsingEngineFactory {

    private final JsonParsingEngine jsonParsingEngine;
    private final GrokParsingEngine grokParsingEngine;

    public ParsingEngineFactory(JsonParsingEngine jsonParsingEngine,
                                GrokParsingEngine grokParsingEngine) {
        this.jsonParsingEngine = jsonParsingEngine;
        this.grokParsingEngine = grokParsingEngine;
    }

    public ParsingEngine getEngine(LogFormat format) {
        return switch (format) {
            case JSON -> jsonParsingEngine;
            case GROK -> grokParsingEngine;
        };
    }
}
