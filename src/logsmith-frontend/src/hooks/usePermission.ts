import { useMemo } from 'react'
import { useAppSelector } from '@/store'

const ADMIN_ROLE = 'ADMIN'

export interface UsePermissionReturn {
  permissions: string[]
  roles: string[]
  hasPermission: (permission: string) => boolean
  hasAnyPermission: (permissions: string[]) => boolean
  hasAllPermissions: (permissions: string[]) => boolean
  hasRole: (role: string) => boolean
  isAdmin: boolean
  isLoading: boolean
}

export function usePermission(): UsePermissionReturn {
  const permissions = useAppSelector((state) => state.rbac.permissions)
  const roles = useAppSelector((state) => state.rbac.roles)
  const status = useAppSelector((state) => state.rbac.status)

  const permissionSet = useMemo(() => new Set(permissions), [permissions])
  const roleSet = useMemo(() => new Set(roles), [roles])

  const hasPermission = useMemo(
    () => (permission: string) => permissionSet.has(permission),
    [permissionSet]
  )

  const hasAnyPermission = useMemo(
    () => (perms: string[]) => perms.some((p) => permissionSet.has(p)),
    [permissionSet]
  )

  const hasAllPermissions = useMemo(
    () => (perms: string[]) => perms.every((p) => permissionSet.has(p)),
    [permissionSet]
  )

  const hasRole = useMemo(
    () => (role: string) => roleSet.has(role),
    [roleSet]
  )

  const isAdmin = useMemo(() => roleSet.has(ADMIN_ROLE), [roleSet])
  const isLoading = status === 'loading'

  return {
    permissions,
    roles,
    hasPermission,
    hasAnyPermission,
    hasAllPermissions,
    hasRole,
    isAdmin,
    isLoading,
  }
}
