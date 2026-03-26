package com.logsmith.normaliser.service;

import com.logsmith.normaliser.client.ParserProfileClient;
import com.logsmith.parser.dto.ParserProfileDto;
import com.logsmith.parser.model.LogFormat;
import com.logsmith.parser.model.TimestampSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CachedProfileServiceTest {

    @Mock
    private ParserProfileClient profileClient;

    private CachedProfileService service;

    @BeforeEach
    void setUp() {
        service = new CachedProfileService(profileClient, 60, 200);
    }

    @Test
    void shouldCacheOnFirstCall() {
        UUID profileId = UUID.randomUUID();
        ParserProfileDto dto = ParserProfileDto.builder()
                .id(profileId)
                .format(LogFormat.GROK)
                .timestampSource(TimestampSource.INGEST_TIME)
                .version(1)
                .build();

        when(profileClient.getProfile(profileId)).thenReturn(dto);

        Optional<ParserProfileDto> result = service.getProfile(profileId);

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(profileId);
        verify(profileClient, times(1)).getProfile(profileId);
    }

    @Test
    void shouldReturnCachedOnSecondCall() {
        UUID profileId = UUID.randomUUID();
        ParserProfileDto dto = ParserProfileDto.builder()
                .id(profileId)
                .format(LogFormat.JSON)
                .version(2)
                .build();

        when(profileClient.getProfile(profileId)).thenReturn(dto);

        service.getProfile(profileId);
        Optional<ParserProfileDto> result = service.getProfile(profileId);

        assertThat(result).isPresent();
        verify(profileClient, times(1)).getProfile(profileId);
    }

    @Test
    void shouldReturnEmptyOnClientFailure() {
        UUID profileId = UUID.randomUUID();
        when(profileClient.getProfile(profileId)).thenThrow(new RuntimeException("Connection refused"));

        Optional<ParserProfileDto> result = service.getProfile(profileId);

        assertThat(result).isEmpty();
    }
}
