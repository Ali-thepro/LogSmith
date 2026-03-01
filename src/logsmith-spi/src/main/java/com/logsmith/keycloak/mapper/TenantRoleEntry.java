package com.logsmith.keycloak.mapper;

import java.util.List;

public record TenantRoleEntry(List<String> roles, List<String> permissions) {}
