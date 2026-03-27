import { describe, it, expect, vi, beforeEach } from 'vitest'
import { configureStore } from '@reduxjs/toolkit'
import rbacReducer, {
  setJwtPermissions,
  removeTenantRole,
  clearRbac,
  fetchUserPermissions,
  fetchAllPermissions,
  fetchTenantRoles,
  type RbacState,
} from '@/store/slices/rbacSlice'
import type { RoleResponse, PermissionResponse, UserRolesResponse } from '@/types'

vi.mock('@/lib/api/services/role.service', () => ({
  roleService: {
    getUserPermissions: vi.fn(),
    getAllPermissions: vi.fn(),
    getTenantRoles: vi.fn(),
  },
}))

const makeStore = (preloadedRbac?: Partial<RbacState>) =>
  configureStore({
    reducer: { rbac: rbacReducer },
    preloadedState: preloadedRbac
      ? { rbac: { ...initialRbacState, ...preloadedRbac } }
      : undefined,
  })

const initialRbacState: RbacState = {
  permissions: [],
  roles: [],
  roleDetails: [],
  allPermissions: [],
  tenantRoles: [],
  status: 'idle',
  allPermissionsStatus: 'idle',
  tenantRolesStatus: 'idle',
  error: null,
  lastRefreshedAt: null,
}

const mockPermission: PermissionResponse = {
  id: 'perm-1',
  name: 'tenant:read',
  description: 'Read tenant data',
  category: 'tenant',
}

const mockRole: RoleResponse = {
  id: 'role-1',
  name: 'Admin',
  description: 'Administrator role',
  isSystem: false,
  isImmutable: false,
  permissions: [mockPermission],
  createdAt: '2024-01-01T00:00:00Z',
  updatedAt: '2024-01-01T00:00:00Z',
}

const mockUserRolesResponse: UserRolesResponse = {
  userId: 'user-123',
  roles: [mockRole],
  effectivePermissions: ['tenant:read', 'tenant:update'],
}

describe('rbacSlice - synchronous actions', () => {
  it('setJwtPermissions sets permissions and roles', () => {
    const store = makeStore()
    const payload = {
      permissions: ['tenant:read', 'tenant:update'],
      roles: ['admin', 'viewer'],
    }

    store.dispatch(setJwtPermissions(payload))

    const state = store.getState().rbac
    expect(state.permissions).toEqual(payload.permissions)
    expect(state.roles).toEqual(payload.roles)
  })

  it('setJwtPermissions does not mutate other state fields', () => {
    const store = makeStore({ error: 'some prior error', status: 'failed' })

    store.dispatch(setJwtPermissions({ permissions: ['tenant:read'], roles: ['viewer'] }))

    const state = store.getState().rbac
    expect(state.error).toBe('some prior error')
    expect(state.status).toBe('failed')
  })

  it('removeTenantRole filters out the role by id', () => {
    const anotherRole: RoleResponse = { ...mockRole, id: 'role-2', name: 'Viewer' }
    const store = makeStore({ tenantRoles: [mockRole, anotherRole] })

    store.dispatch(removeTenantRole('role-1'))

    const state = store.getState().rbac
    expect(state.tenantRoles).toHaveLength(1)
    expect(state.tenantRoles[0].id).toBe('role-2')
  })

  it('removeTenantRole is a no-op when id does not exist', () => {
    const store = makeStore({ tenantRoles: [mockRole] })

    store.dispatch(removeTenantRole('non-existent-id'))

    const state = store.getState().rbac
    expect(state.tenantRoles).toHaveLength(1)
  })

  it('clearRbac resets state to initial values', () => {
    const store = makeStore({
      permissions: ['tenant:read'],
      roles: ['admin'],
      roleDetails: [mockRole],
      status: 'succeeded',
      error: 'some error',
      lastRefreshedAt: 1234567890,
    })

    store.dispatch(clearRbac())

    const state = store.getState().rbac
    expect(state).toEqual(initialRbacState)
  })
})

describe('rbacSlice - fetchUserPermissions', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('pending does NOT set status to loading when already succeeded (background refresh)', async () => {
    const store = makeStore({ status: 'succeeded' })

    store.dispatch(fetchUserPermissions.pending('req-id', undefined, undefined))

    const state = store.getState().rbac
    expect(state.status).toBe('succeeded')
  })

  it('pending sets status to loading when status is idle (initial load)', () => {
    const store = makeStore({ status: 'idle' })

    store.dispatch(fetchUserPermissions.pending('req-id', undefined, undefined))

    const state = store.getState().rbac
    expect(state.status).toBe('loading')
  })

  it('pending sets status to loading when status is failed', () => {
    const store = makeStore({ status: 'failed' })

    store.dispatch(fetchUserPermissions.pending('req-id', undefined, undefined))

    const state = store.getState().rbac
    expect(state.status).toBe('loading')
  })

  it('pending clears the error field', () => {
    const store = makeStore({ status: 'failed', error: 'previous error' })

    store.dispatch(fetchUserPermissions.pending('req-id', undefined, undefined))

    const state = store.getState().rbac
    expect(state.error).toBeNull()
  })

  it('fulfilled sets permissions, roles, roleDetails, and lastRefreshedAt', async () => {
    const { roleService } = await import('@/lib/api/services/role.service')
    vi.mocked(roleService.getUserPermissions).mockResolvedValue(mockUserRolesResponse)

    const store = makeStore()
    await store.dispatch(fetchUserPermissions())

    const state = store.getState().rbac
    expect(state.status).toBe('succeeded')
    expect(state.permissions).toEqual(mockUserRolesResponse.effectivePermissions)
    expect(state.roles).toEqual(mockUserRolesResponse.roles.map((r) => r.name))
    expect(state.roleDetails).toEqual(mockUserRolesResponse.roles)
    expect(state.error).toBeNull()
    expect(state.lastRefreshedAt).toBeTypeOf('number')
  })

  it('rejected clears permissions, roles, roleDetails and sets status to failed', async () => {
    const { roleService } = await import('@/lib/api/services/role.service')
    vi.mocked(roleService.getUserPermissions).mockRejectedValue(
      new Error('Network error')
    )

    const store = makeStore({
      permissions: ['tenant:read'],
      roles: ['admin'],
      roleDetails: [mockRole],
      status: 'succeeded',
    })

    await store.dispatch(fetchUserPermissions())

    const state = store.getState().rbac
    expect(state.status).toBe('failed')
    expect(state.permissions).toEqual([])
    expect(state.roles).toEqual([])
    expect(state.roleDetails).toEqual([])
    expect(state.error).toBe('Network error')
  })
})

describe('rbacSlice - fetchAllPermissions', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('pending sets allPermissionsStatus to loading', () => {
    const store = makeStore()

    store.dispatch(fetchAllPermissions.pending('req-id', undefined, undefined))

    const state = store.getState().rbac
    expect(state.allPermissionsStatus).toBe('loading')
  })

  it('fulfilled sets allPermissions and allPermissionsStatus to succeeded', async () => {
    const { roleService } = await import('@/lib/api/services/role.service')
    const permissions: PermissionResponse[] = [mockPermission]
    vi.mocked(roleService.getAllPermissions).mockResolvedValue(permissions)

    const store = makeStore()
    await store.dispatch(fetchAllPermissions())

    const state = store.getState().rbac
    expect(state.allPermissionsStatus).toBe('succeeded')
    expect(state.allPermissions).toEqual(permissions)
  })

  it('rejected sets allPermissionsStatus to failed', async () => {
    const { roleService } = await import('@/lib/api/services/role.service')
    vi.mocked(roleService.getAllPermissions).mockRejectedValue(new Error('Server error'))

    const store = makeStore()
    await store.dispatch(fetchAllPermissions())

    const state = store.getState().rbac
    expect(state.allPermissionsStatus).toBe('failed')
  })
})

describe('rbacSlice - fetchTenantRoles', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('pending sets tenantRolesStatus to loading', () => {
    const store = makeStore()

    store.dispatch(fetchTenantRoles.pending('req-id', undefined, undefined))

    const state = store.getState().rbac
    expect(state.tenantRolesStatus).toBe('loading')
  })

  it('fulfilled sets tenantRoles and tenantRolesStatus to succeeded', async () => {
    const { roleService } = await import('@/lib/api/services/role.service')
    vi.mocked(roleService.getTenantRoles).mockResolvedValue([mockRole])

    const store = makeStore()
    await store.dispatch(fetchTenantRoles())

    const state = store.getState().rbac
    expect(state.tenantRolesStatus).toBe('succeeded')
    expect(state.tenantRoles).toEqual([mockRole])
  })

  it('rejected sets tenantRolesStatus to failed', async () => {
    const { roleService } = await import('@/lib/api/services/role.service')
    vi.mocked(roleService.getTenantRoles).mockRejectedValue(new Error('Server error'))

    const store = makeStore()
    await store.dispatch(fetchTenantRoles())

    const state = store.getState().rbac
    expect(state.tenantRolesStatus).toBe('failed')
  })
})

describe('rbacSlice - tenant/setCurrentTenant action', () => {
  it('resets status, tenantRolesStatus, and allPermissionsStatus to idle on tenant switch', () => {
    const store = makeStore({
      status: 'succeeded',
      tenantRolesStatus: 'succeeded',
      allPermissionsStatus: 'succeeded',
    })

    store.dispatch({ type: 'tenant/setCurrentTenant', payload: { id: 'tenant-2' } })

    const state = store.getState().rbac
    expect(state.status).toBe('idle')
    expect(state.tenantRolesStatus).toBe('idle')
    expect(state.allPermissionsStatus).toBe('idle')
  })

  it('does not clear permissions or roles on tenant switch', () => {
    const store = makeStore({
      permissions: ['tenant:read'],
      roles: ['admin'],
      status: 'succeeded',
    })

    store.dispatch({ type: 'tenant/setCurrentTenant', payload: { id: 'tenant-2' } })

    const state = store.getState().rbac
    expect(state.permissions).toEqual(['tenant:read'])
    expect(state.roles).toEqual(['admin'])
  })
})
