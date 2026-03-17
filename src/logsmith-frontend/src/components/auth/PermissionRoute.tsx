import type { ReactNode } from 'react'
import { useLocation, Navigate, matchPath } from 'react-router-dom'
import { usePermission } from '@/hooks/usePermission'
import { routePermissionMap } from '@/config/route-permissions'

interface PermissionRouteProps {
  children: ReactNode
}

export function PermissionRoute({ children }: PermissionRouteProps) {
  const location = useLocation()
  const { hasPermission, isLoading } = usePermission()

  if (isLoading) {
    return (
      <div className="min-h-[50vh] flex items-center justify-center">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary" />
      </div>
    )
  }

  for (const [pattern, permission] of Object.entries(routePermissionMap)) {
    if (matchPath(pattern, location.pathname) && !hasPermission(permission)) {
      return <Navigate to="/forbidden" replace />
    }
  }

  return <>{children}</>
}
