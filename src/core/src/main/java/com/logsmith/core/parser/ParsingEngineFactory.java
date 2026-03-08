package com.logsmith.core.parser;

import com.logsmith.core.entity.LogFormat;
import org.springframework.stereotype.Component;

@Component
public class ParsingEngineFactory {

    private final JsonParsingEngine jsonParsingEngine;
    private final GrokParsingEngine grokParsingEngine;
    private final RegexParsingEngine regexParsingEngine;

    public ParsingEngineFactory(JsonParsingEngine jsonParsingEngine,
                                GrokParsingEngine grokParsingEngine,
                                RegexParsingEngine regexParsingEngine) {
        this.jsonParsingEngine = jsonParsingEngine;
        this.grokParsingEngine = grokParsingEngine;
        this.regexParsingEngine = regexParsingEngine;
    }

    public ParsingEngine getEngine(LogFormat format) {
        return switch (format) {
            case JSON -> jsonParsingEngine;
            case GROK -> grokParsingEngine;
            case REGEX -> regexParsingEngine;
        };
    }
}
