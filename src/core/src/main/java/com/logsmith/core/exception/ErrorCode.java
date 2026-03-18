package com.logsmith.core.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    // Auth
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "Unauthorized"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Access denied"),

    // Resources
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "User not found"),
    TENANT_NOT_FOUND(HttpStatus.NOT_FOUND, "Tenant not found"),
    INVITATION_NOT_FOUND(HttpStatus.NOT_FOUND, "Invitation not found"),
    MEMBER_ALREADY_EXISTS(HttpStatus.CONFLICT, "User is already a member"),
    INVITATION_ALREADY_EXISTS(HttpStatus.CONFLICT, "Invitation already sent to this email"),
    USER_EXISTS(HttpStatus.CONFLICT, "User already exists"),
    TENANT_EXISTS(HttpStatus.CONFLICT, "Tenant already exists"),
    PARSER_PROFILE_NOT_FOUND(HttpStatus.NOT_FOUND, "Parser profile not found"),
    PARSER_PROFILE_EXISTS(HttpStatus.CONFLICT, "Parser profile for this Log Service already exists"),
    PARSER_PROFILE_VERSION_NOT_FOUND(HttpStatus.NOT_FOUND, "Parser profile version not found"),
    TEMPLATE_NOT_FOUND(HttpStatus.NOT_FOUND, "Parser template not found"),
    INVALID_PARSER_CONFIG(HttpStatus.BAD_REQUEST, "Invalid parser configuration"),
    INGESTION_KEY_NOT_FOUND(HttpStatus.NOT_FOUND, "Ingestion key not found"),
    SERVICE_NOT_FOUND(HttpStatus.NOT_FOUND, "Service not found"),
    SERVICE_EXISTS(HttpStatus.CONFLICT, "Service with this name already exists"),

    // RBAC
    ROLE_NOT_FOUND(HttpStatus.NOT_FOUND, "Role not found"),
    ROLE_IMMUTABLE(HttpStatus.FORBIDDEN, "Role is immutable and cannot be modified"),
    ROLE_IS_SYSTEM(HttpStatus.FORBIDDEN, "System roles cannot be deleted"),
    PERMISSION_NOT_FOUND(HttpStatus.NOT_FOUND, "Permission not found"),

    // Alert
    ALERT_RULE_NOT_FOUND(HttpStatus.NOT_FOUND, "Alert rule not found"),
    ALERT_RULE_EXISTS(HttpStatus.CONFLICT, "Alert rule with this name already exists in this tenant"),
    ALERT_RULE_INVALID_TYPE(HttpStatus.BAD_REQUEST, "Only THRESHOLD and SILENCE alert types are supported"),
    ALERT_RULE_THRESHOLD_REQUIRED(HttpStatus.BAD_REQUEST, "Threshold is required for THRESHOLD alerts"),
    ALERT_RULE_NOT_OWNER(HttpStatus.FORBIDDEN, "Only the creator or an admin can modify this alert rule"),
    ALERT_NOTIFICATION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to send test notification"),

    // Keycloak
    KEYCLOAK_ERROR(HttpStatus.SERVICE_UNAVAILABLE, "Identity service unavailable"),

    // Validation & General
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Validation failed"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error");

    private final HttpStatus status;
    private final String message;
}
