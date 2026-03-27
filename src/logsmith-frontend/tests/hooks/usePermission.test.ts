import { describe, it, expect } from 'vitest'
import { renderHook } from '@testing-library/react'
import type { ReactNode } from 'react'
import { createElement } from 'react'
import { Provider } from 'react-redux'
import { usePermission } from '@/hooks/usePermission'
import { setupStore } from '../test-utils'
import type { RbacState } from '@/store/slices/rbacSlice'

const baseRbacState: RbacState = {
  permissions: [],
  roles: [],
  roleDetails: [],
  allPermissions: [],
  tenantRoles: [],
  status: 'succeeded',
  allPermissionsStatus: 'idle',
  tenantRolesStatus: 'idle',
  error: null,
  lastRefreshedAt: null,
}

function createWrapper(rbac: Partial<RbacState> = {}) {
  const store = setupStore({ rbac: { ...baseRbacState, ...rbac } })
  return function Wrapper({ children }: { children: ReactNode }) {
    return createElement(Provider, { store, children }) // eslint-disable-line react/no-children-prop
  }
}

describe('usePermission', () => {
  it('hasPermission returns true for a permission the user has', () => {
    const { result } = renderHook(() => usePermission(), {
      wrapper: createWrapper({ permissions: ['service:read'] }),
    })

    expect(result.current.hasPermission('service:read')).toBe(true)
  })

  it('hasPermission returns false for a permission the user does not have', () => {
    const { result } = renderHook(() => usePermission(), {
      wrapper: createWrapper({ permissions: ['log:read'] }),
    })

    expect(result.current.hasPermission('service:read')).toBe(false)
  })

  it('hasAnyPermission returns true when at least one of the given permissions matches', () => {
    const { result } = renderHook(() => usePermission(), {
      wrapper: createWrapper({ permissions: ['log:read'] }),
    })

    expect(result.current.hasAnyPermission(['service:read', 'log:read'])).toBe(true)
  })

  it('hasAnyPermission returns false when none of the given permissions match', () => {
    const { result } = renderHook(() => usePermission(), {
      wrapper: createWrapper({ permissions: ['role:read'] }),
    })

    expect(result.current.hasAnyPermission(['service:read', 'log:read'])).toBe(false)
  })

  it('hasAllPermissions returns true when the user has all of the given permissions', () => {
    const { result } = renderHook(() => usePermission(), {
      wrapper: createWrapper({ permissions: ['service:read', 'log:read', 'role:read'] }),
    })

    expect(result.current.hasAllPermissions(['service:read', 'log:read'])).toBe(true)
  })

  it('hasAllPermissions returns false when the user is missing any of the given permissions', () => {
    const { result } = renderHook(() => usePermission(), {
      wrapper: createWrapper({ permissions: ['service:read'] }),
    })

    expect(result.current.hasAllPermissions(['service:read', 'log:read'])).toBe(false)
  })

  it('hasRole returns true for a role the user has', () => {
    const { result } = renderHook(() => usePermission(), {
      wrapper: createWrapper({ roles: ['VIEWER'] }),
    })

    expect(result.current.hasRole('VIEWER')).toBe(true)
  })

  it('hasRole returns false for a role the user does not have', () => {
    const { result } = renderHook(() => usePermission(), {
      wrapper: createWrapper({ roles: ['VIEWER'] }),
    })

    expect(result.current.hasRole('ADMIN')).toBe(false)
  })

  it('isAdmin is true when the user has the ADMIN role', () => {
    const { result } = renderHook(() => usePermission(), {
      wrapper: createWrapper({ roles: ['ADMIN'] }),
    })

    expect(result.current.isAdmin).toBe(true)
  })

  it('isAdmin is false when the user does not have the ADMIN role', () => {
    const { result } = renderHook(() => usePermission(), {
      wrapper: createWrapper({ roles: ['VIEWER', 'EDITOR'] }),
    })

    expect(result.current.isAdmin).toBe(false)
  })

  it('isLoading is true when rbac status is loading', () => {
    const { result } = renderHook(() => usePermission(), {
      wrapper: createWrapper({ status: 'loading' }),
    })

    expect(result.current.isLoading).toBe(true)
  })

  it('isLoading is false when rbac status is succeeded', () => {
    const { result } = renderHook(() => usePermission(), {
      wrapper: createWrapper({ status: 'succeeded' }),
    })

    expect(result.current.isLoading).toBe(false)
  })
})
