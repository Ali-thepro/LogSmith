import { useEffect, useRef, type ReactNode } from 'react'
import { useAuthContext } from 'react-oauth2-code-pkce'
import { useAppDispatch, useAppSelector } from '@/store'
import { setJwtPermissions, fetchUserPermissions } from '@/store/slices/rbacSlice'
import { parseJwtPermissions } from '@/lib/rbac/parse-jwt-permissions'
import { useRbacRefresh } from '@/hooks/useRbacRefresh'
import type { TokenData } from '@/types'

interface RbacInitializerProps {
  children: ReactNode
}

/**
 * Stable key derived from the JWT's organization_roles claim for the active tenant.
 * react-oauth2-code-pkce silently refreshes the access token every ~10s when it
 * expires, producing a new tokenData object reference even though the claims are
 * identical. By comparing a serialised snapshot we avoid re-dispatching
 * setJwtPermissions + fetchUserPermissions on every silent refresh.
 */
function useStableOrgRolesKey(
  tokenData: unknown,
  tenantKeycloakOrgId: string | null
): string | null {
  if (!tenantKeycloakOrgId) return null

  const td = tokenData as TokenData | undefined
  const orgRoles = td?.organization_roles?.[tenantKeycloakOrgId]
  if (!orgRoles) return null

  // Sorted so key ordering doesn't cause false positives
  const roles = [...(orgRoles.roles ?? [])].sort()
  const permissions = [...(orgRoles.permissions ?? [])].sort()
  return JSON.stringify({ roles, permissions })
}

export function RbacInitializer({ children }: RbacInitializerProps) {
  const { tokenData } = useAuthContext()
  const dispatch = useAppDispatch()
  const currentTenant = useAppSelector((state) => state.tenant.currentTenant)
  const tenantKeycloakOrgId = currentTenant?.keycloakOrgId ?? null

  const orgRolesKey = useStableOrgRolesKey(tokenData, tenantKeycloakOrgId)
  const prevKeyRef = useRef<string | null>(null)

  useEffect(() => {
    if (!tenantKeycloakOrgId) return

    // Skip if the claim hasn't actually changed
    if (orgRolesKey === prevKeyRef.current) return
    prevKeyRef.current = orgRolesKey

    const { roles, permissions } = parseJwtPermissions(
      tokenData as TokenData | undefined,
      tenantKeycloakOrgId
    )
    dispatch(setJwtPermissions({ permissions, roles }))
    dispatch(fetchUserPermissions())
  }, [orgRolesKey, tenantKeycloakOrgId, dispatch, tokenData])

  useRbacRefresh(tenantKeycloakOrgId)

  return <>{children}</>
}
