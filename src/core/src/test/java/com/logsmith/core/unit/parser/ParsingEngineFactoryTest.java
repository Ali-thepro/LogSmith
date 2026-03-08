package com.logsmith.core.unit.parser;

import com.logsmith.core.entity.LogFormat;
import com.logsmith.core.parser.GrokParsingEngine;
import com.logsmith.core.parser.JsonParsingEngine;
import com.logsmith.core.parser.ParsingEngineFactory;
import com.logsmith.core.parser.RegexParsingEngine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class ParsingEngineFactoryTest {

    @Mock
    private JsonParsingEngine jsonEngine;

    @Mock
    private GrokParsingEngine grokEngine;

    @Mock
    private RegexParsingEngine regexEngine;

    @InjectMocks
    private ParsingEngineFactory factory;

    @Test
    @DisplayName("should return JSON engine for JSON format")
    void shouldReturnJsonEngine() {
        assertThat(factory.getEngine(LogFormat.JSON)).isSameAs(jsonEngine);
    }

    @Test
    @DisplayName("should return Grok engine for GROK format")
    void shouldReturnGrokEngine() {
        assertThat(factory.getEngine(LogFormat.GROK)).isSameAs(grokEngine);
    }

    @Test
    @DisplayName("should return Regex engine for REGEX format")
    void shouldReturnRegexEngine() {
        assertThat(factory.getEngine(LogFormat.REGEX)).isSameAs(regexEngine);
    }
}
