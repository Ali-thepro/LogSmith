package com.logsmith.core.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvitationResponse {
    private String id;
    private String tenantId;
    private String email;
    private String firstName;
    private String lastName;
    private Instant sentDate;
    private Instant expiresAt;
    private InvitationStatus status;
    private String inviteLink;
}
