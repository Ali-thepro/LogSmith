import { describe, it, expect } from 'vitest'
import { parseJwtPermissions } from '@/lib/rbac/parse-jwt-permissions'
import type { TokenData } from '@/types'

const baseTokenData: TokenData = {
  sub: 'user-123',
  email: 'user@example.com',
  preferred_username: 'testuser',
  exp: Math.floor(Date.now() / 1000) + 3600,
  iat: Math.floor(Date.now() / 1000),
  iss: 'http://localhost:8180/realms/logsmith',
}

const tenantOrgId = 'org-abc-123'

describe('parseJwtPermissions', () => {
  it('returns empty arrays when tokenData is undefined', () => {
    const result = parseJwtPermissions(undefined, tenantOrgId)

    expect(result).toEqual({ roles: [], permissions: [] })
  })

  it('returns empty arrays when tenantKeycloakOrgId is null', () => {
    const tokenData: TokenData = {
      ...baseTokenData,
      organization_roles: {
        [tenantOrgId]: { roles: ['admin'], permissions: ['tenant:read'] },
      },
    }

    const result = parseJwtPermissions(tokenData, null)

    expect(result).toEqual({ roles: [], permissions: [] })
  })

  it('returns empty arrays when organization_roles claim is missing', () => {
    const tokenData: TokenData = { ...baseTokenData }

    const result = parseJwtPermissions(tokenData, tenantOrgId)

    expect(result).toEqual({ roles: [], permissions: [] })
  })

  it('returns empty arrays when tenant not found in organization_roles', () => {
    const tokenData: TokenData = {
      ...baseTokenData,
      organization_roles: {
        'org-different-id': { roles: ['admin'], permissions: ['tenant:read'] },
      },
    }

    const result = parseJwtPermissions(tokenData, tenantOrgId)

    expect(result).toEqual({ roles: [], permissions: [] })
  })

  it('returns roles and permissions for matching tenant', () => {
    const expectedRoles = ['admin', 'viewer']
    const expectedPermissions = ['tenant:read', 'tenant:update', 'role:read']

    const tokenData: TokenData = {
      ...baseTokenData,
      organization_roles: {
        'org-other': { roles: ['user'], permissions: ['service:read'] },
        [tenantOrgId]: { roles: expectedRoles, permissions: expectedPermissions },
      },
    }

    const result = parseJwtPermissions(tokenData, tenantOrgId)

    expect(result).toEqual({ roles: expectedRoles, permissions: expectedPermissions })
  })

  it('returns empty array for roles when roles is undefined in the claim', () => {
    const tokenData: TokenData = {
      ...baseTokenData,
      organization_roles: {
        [tenantOrgId]: {
          roles: undefined as unknown as string[],
          permissions: ['tenant:read'],
        },
      },
    }

    const result = parseJwtPermissions(tokenData, tenantOrgId)

    expect(result.roles).toEqual([])
    expect(result.permissions).toEqual(['tenant:read'])
  })

  it('returns empty array for permissions when permissions is undefined in the claim', () => {
    const tokenData: TokenData = {
      ...baseTokenData,
      organization_roles: {
        [tenantOrgId]: {
          roles: ['admin'],
          permissions: undefined as unknown as string[],
        },
      },
    }

    const result = parseJwtPermissions(tokenData, tenantOrgId)

    expect(result.roles).toEqual(['admin'])
    expect(result.permissions).toEqual([])
  })
})
