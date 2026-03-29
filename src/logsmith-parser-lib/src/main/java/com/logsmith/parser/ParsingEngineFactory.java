package com.logsmith.parser;

import com.logsmith.parser.model.LogFormat;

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
