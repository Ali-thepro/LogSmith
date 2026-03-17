import type { TokenData } from '@/types'

interface JwtPermissions {
  roles: string[]
  permissions: string[]
}

export function parseJwtPermissions(
  tokenData: TokenData | undefined,
  tenantKeycloakOrgId: string | null
): JwtPermissions {
  if (!tokenData || !tenantKeycloakOrgId) {
    return { roles: [], permissions: [] }
  }

  const orgRoles = tokenData.organization_roles
  if (!orgRoles) {
    return { roles: [], permissions: [] }
  }

  const tenantRoles = orgRoles[tenantKeycloakOrgId]
  if (!tenantRoles) {
    return { roles: [], permissions: [] }
  }

  return {
    roles: tenantRoles.roles ?? [],
    permissions: tenantRoles.permissions ?? [],
  }
}
