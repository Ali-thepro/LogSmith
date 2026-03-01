package com.logsmith.core.controller.internal;

import com.logsmith.core.service.RoleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/internal/users")
@RequiredArgsConstructor
public class InternalPermissionController {

    private final RoleService roleService;

    @GetMapping("/{keycloakUserId}/permissions")
    public ResponseEntity<Map<String, Map<String, Object>>> getUserPermissions(
            @PathVariable String keycloakUserId) {
        log.debug("Fetching permissions for Keycloak user: {}", keycloakUserId);
        Map<String, Map<String, Object>> permissions =
                roleService.getUserPermissionsForAllTenants(keycloakUserId);
        return ResponseEntity.ok(permissions);
    }
}
