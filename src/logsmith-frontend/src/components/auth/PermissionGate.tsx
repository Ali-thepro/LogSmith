import type { ReactNode } from 'react'
import { usePermission } from '@/hooks/usePermission'

interface PermissionGateProps {
  permission?: string
  permissions?: string[]
  requireAll?: boolean
  behavior?: 'hide' | 'disable'
  fallback?: ReactNode
  children: ReactNode
}

export function PermissionGate({
  permission,
  permissions,
  requireAll = false,
  behavior = 'hide',
  fallback,
  children,
}: PermissionGateProps) {
  const { hasPermission, hasAnyPermission, hasAllPermissions } = usePermission()

  const hasAccess = (() => {
    if (permission) {
      return hasPermission(permission)
    }
    if (permissions && permissions.length > 0) {
      return requireAll ? hasAllPermissions(permissions) : hasAnyPermission(permissions)
    }
    return true
  })()

  if (hasAccess) {
    return <>{children}</>
  }

  if (behavior === 'disable') {
    return (
      <fieldset disabled className="opacity-50 border-0 p-0 m-0" aria-disabled="true">
        {children}
      </fieldset>
    )
  }

  return <>{fallback ?? null}</>
}
