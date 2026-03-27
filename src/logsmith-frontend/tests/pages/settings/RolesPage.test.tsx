import { describe, it, expect } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { renderWithProviders } from '../../test-utils'
import { RolesPage } from '@/pages/settings/RolesPage'
import { server } from '../../mocks/server'
import type { PreloadedState } from '../../test-utils'
import type { RoleResponse } from '@/types'

// RolesPage dispatches fetchTenantRoles on mount. By default the MSW handler returns [].
// Tests that need specific roles in the list override the handler via server.use().

const mockSystemRole: RoleResponse = {
  id: 'role-1',
  name: 'ADMIN',
  description: 'Full access',
  isSystem: true,
  isImmutable: true,
  permissions: [{ id: 'p1', name: 'tenant:read', description: 'Read tenant', category: 'tenant' }],
  createdAt: '2026-01-01T00:00:00Z',
  updatedAt: '2026-01-01T00:00:00Z',
}

const mockCustomRole: RoleResponse = {
  id: 'role-2',
  name: 'Custom Editor',
  description: 'Custom role',
  isSystem: false,
  isImmutable: false,
  permissions: [{ id: 'p2', name: 'log:read', description: 'Read logs', category: 'log' }],
  createdAt: '2026-01-01T00:00:00Z',
  updatedAt: '2026-01-01T00:00:00Z',
}

describe('RolesPage', () => {
  const defaultState: PreloadedState = {
    rbac: {
      permissions: ['role:read', 'role:create', 'role:update', 'role:delete'],
      roles: ['ADMIN'],
      roleDetails: [],
      allPermissions: [],
      tenantRoles: [],
      tenantRolesStatus: 'idle',
      allPermissionsStatus: 'idle',
      status: 'succeeded',
      error: null,
      lastRefreshedAt: null,
    },
  }

  it('renders breadcrumbs with "Settings" and "Roles"', async () => {
    server.use(
      http.get('/api/roles', () => HttpResponse.json([mockSystemRole, mockCustomRole]))
    )

    renderWithProviders(<RolesPage />, { preloadedState: defaultState })

    await waitFor(() => {
      expect(screen.getByRole('link', { name: 'Settings' })).toBeInTheDocument()
    })
    expect(screen.getByText('Roles')).toBeInTheDocument()
  })

  it('renders page title "Roles & Permissions"', async () => {
    server.use(
      http.get('/api/roles', () => HttpResponse.json([]))
    )

    renderWithProviders(<RolesPage />, { preloadedState: defaultState })

    await waitFor(() => {
      expect(screen.getByText('Roles & Permissions')).toBeInTheDocument()
    })
  })

  it('renders system roles section when system roles exist', async () => {
    server.use(
      http.get('/api/roles', () => HttpResponse.json([mockSystemRole, mockCustomRole]))
    )

    renderWithProviders(<RolesPage />, { preloadedState: defaultState })

    await waitFor(() => {
      expect(screen.getByText('System Roles')).toBeInTheDocument()
      expect(screen.getByText('ADMIN')).toBeInTheDocument()
    })
  })

  it('renders custom roles section', async () => {
    server.use(
      http.get('/api/roles', () => HttpResponse.json([mockSystemRole, mockCustomRole]))
    )

    renderWithProviders(<RolesPage />, { preloadedState: defaultState })

    await waitFor(() => {
      expect(screen.getByText('Custom Roles')).toBeInTheDocument()
      expect(screen.getByText('Custom Editor')).toBeInTheDocument()
    })
  })

  it('shows "No custom roles yet" when no custom roles exist', async () => {
    server.use(
      http.get('/api/roles', () => HttpResponse.json([mockSystemRole]))
    )

    renderWithProviders(<RolesPage />, { preloadedState: defaultState })

    await waitFor(() => {
      expect(screen.getByText(/no custom roles yet/i)).toBeInTheDocument()
    })
  })

  it('shows "Create Role" button when user has role:create permission', async () => {
    server.use(
      http.get('/api/roles', () => HttpResponse.json([]))
    )

    renderWithProviders(<RolesPage />, { preloadedState: defaultState })

    await waitFor(() => {
      expect(screen.getByText('Roles & Permissions')).toBeInTheDocument()
    })
    expect(screen.getByRole('button', { name: /create role/i })).toBeInTheDocument()
  })

  it('hides "Create Role" button when user lacks role:create permission', async () => {
    server.use(
      http.get('/api/roles', () => HttpResponse.json([]))
    )

    const stateWithoutCreate: PreloadedState = {
      ...defaultState,
      rbac: {
        ...defaultState.rbac,
        permissions: ['role:read'],
      },
    }

    renderWithProviders(<RolesPage />, { preloadedState: stateWithoutCreate })

    await waitFor(() => {
      expect(screen.getByText('Custom Roles')).toBeInTheDocument()
    })
    expect(screen.queryByRole('button', { name: /create role/i })).not.toBeInTheDocument()
  })

  it('renders loading skeletons when tenantRolesStatus is loading', () => {
    const loadingState: PreloadedState = {
      ...defaultState,
      rbac: {
        ...defaultState.rbac,
        tenantRolesStatus: 'loading',
        tenantRoles: [],
      },
    }

    const { container } = renderWithProviders(<RolesPage />, { preloadedState: loadingState })

    const skeletons = container.querySelectorAll('.animate-pulse')
    expect(skeletons.length).toBeGreaterThan(0)
  })

  it('does not render system roles section when no system roles exist', async () => {
    server.use(
      http.get('/api/roles', () => HttpResponse.json([mockCustomRole]))
    )

    renderWithProviders(<RolesPage />, { preloadedState: defaultState })

    await waitFor(() => {
      expect(screen.getByText('Custom Roles')).toBeInTheDocument()
    })
    expect(screen.queryByText('System Roles')).not.toBeInTheDocument()
  })

  it('renders empty custom roles section when MSW returns empty list', async () => {
    server.use(
      http.get('/api/roles', () => HttpResponse.json([]))
    )

    renderWithProviders(<RolesPage />, { preloadedState: defaultState })

    await waitFor(() => {
      expect(screen.getByText('Custom Roles')).toBeInTheDocument()
    })
    expect(screen.getByText(/no custom roles yet/i)).toBeInTheDocument()
  })
})
