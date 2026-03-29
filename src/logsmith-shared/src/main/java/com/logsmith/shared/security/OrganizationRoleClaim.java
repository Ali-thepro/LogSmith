package com.logsmith.shared.security;

import java.util.List;

public record OrganizationRoleClaim(List<String> roles, List<String> permissions) {
    public OrganizationRoleClaim {
        roles = roles != null ? List.copyOf(roles) : List.of();
        permissions = permissions != null ? List.copyOf(permissions) : List.of();
    }
}
