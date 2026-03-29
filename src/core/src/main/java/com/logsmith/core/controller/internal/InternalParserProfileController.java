package com.logsmith.core.controller.internal;

import com.logsmith.core.dto.response.ParserProfileResponse;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.entity.ParserProfile;
import com.logsmith.core.repository.ParserProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/internal/parser-profiles")
@RequiredArgsConstructor
public class InternalParserProfileController {

    private final ParserProfileRepository parserProfileRepository;

    @GetMapping("/{id}")
    public ResponseEntity<ParserProfileResponse> getProfileById(@PathVariable UUID id) {
        ParserProfile profile = parserProfileRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND));
        return ResponseEntity.ok(ParserProfileResponse.fromEntity(profile));
    }
}
