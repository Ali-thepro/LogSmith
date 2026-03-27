import { describe, it, expect, vi } from 'vitest'
import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { renderWithProviders } from '../../../test-utils'
import { RoleCard } from '@/pages/settings/components/RoleCard'
import type { PreloadedState } from '../../../test-utils'
import type { RoleResponse } from '@/types'

const mockSystemImmutableRole: RoleResponse = {
  id: 'role-1',
  name: 'ADMIN',
  description: 'Full access',
  isSystem: true,
  isImmutable: true,
  permissions: [
    { id: 'p1', name: 'tenant:read', description: 'Read tenant', category: 'tenant' },
    { id: 'p2', name: 'log:read', description: 'Read logs', category: 'log' },
  ],
  createdAt: '2026-01-01T00:00:00Z',
  updatedAt: '2026-01-01T00:00:00Z',
}

const mockCustomRole: RoleResponse = {
  id: 'role-2',
  name: 'Custom Editor',
  description: 'Custom role description',
  isSystem: false,
  isImmutable: false,
  permissions: [
    { id: 'p3', name: 'log:write', description: 'Write logs', category: 'log' },
  ],
  createdAt: '2026-01-01T00:00:00Z',
  updatedAt: '2026-01-01T00:00:00Z',
}

const mockNonSystemImmutableRole: RoleResponse = {
  id: 'role-3',
  name: 'Viewer',
  description: 'Read-only access',
  isSystem: false,
  isImmutable: true,
  permissions: [],
  createdAt: '2026-01-01T00:00:00Z',
  updatedAt: '2026-01-01T00:00:00Z',
}

describe('RoleCard', () => {
  const adminState: PreloadedState = {
    rbac: {
      permissions: ['role:read', 'role:update', 'role:delete'],
      roles: ['ADMIN'],
      roleDetails: [],
      allPermissions: [],
      tenantRoles: [],
      status: 'succeeded',
      allPermissionsStatus: 'idle',
      tenantRolesStatus: 'idle',
      error: null,
      lastRefreshedAt: null,
    },
  }

  const readOnlyState: PreloadedState = {
    rbac: {
      permissions: ['role:read'],
      roles: ['VIEWER'],
      roleDetails: [],
      allPermissions: [],
      tenantRoles: [],
      status: 'succeeded',
      allPermissionsStatus: 'idle',
      tenantRolesStatus: 'idle',
      error: null,
      lastRefreshedAt: null,
    },
  }

  it('renders role name and description', () => {
    renderWithProviders(<RoleCard role={mockCustomRole} />, { preloadedState: adminState })

    expect(screen.getByText('Custom Editor')).toBeInTheDocument()
    expect(screen.getByText('Custom role description')).toBeInTheDocument()
  })

  it('shows "System" badge for system roles', () => {
    renderWithProviders(<RoleCard role={mockSystemImmutableRole} />, { preloadedState: adminState })

    expect(screen.getByText('System')).toBeInTheDocument()
  })

  it('does not show "System" badge for non-system roles', () => {
    renderWithProviders(<RoleCard role={mockCustomRole} />, { preloadedState: adminState })

    expect(screen.queryByText('System')).not.toBeInTheDocument()
  })

  it('shows "Immutable" badge for immutable roles', () => {
    renderWithProviders(<RoleCard role={mockSystemImmutableRole} />, { preloadedState: adminState })

    expect(screen.getByText('Immutable')).toBeInTheDocument()
  })

  it('does not show "Immutable" badge for mutable roles', () => {
    renderWithProviders(<RoleCard role={mockCustomRole} />, { preloadedState: adminState })

    expect(screen.queryByText('Immutable')).not.toBeInTheDocument()
  })

  it('shows permission count for a role with multiple permissions', () => {
    renderWithProviders(<RoleCard role={mockSystemImmutableRole} />, { preloadedState: adminState })

    expect(screen.getByText('2 permissions')).toBeInTheDocument()
  })

  it('shows singular "permission" when role has exactly one permission', () => {
    renderWithProviders(<RoleCard role={mockCustomRole} />, { preloadedState: adminState })

    expect(screen.getByText('1 permission')).toBeInTheDocument()
  })

  it('shows "0 permissions" when role has no permissions', () => {
    renderWithProviders(<RoleCard role={mockNonSystemImmutableRole} />, { preloadedState: adminState })

    expect(screen.getByText('0 permissions')).toBeInTheDocument()
  })

  it('shows "View" button for immutable roles', () => {
    renderWithProviders(<RoleCard role={mockSystemImmutableRole} />, { preloadedState: adminState })

    expect(screen.getByRole('button', { name: /view/i })).toBeInTheDocument()
  })

  it('does not show "Edit" button for immutable roles', () => {
    renderWithProviders(<RoleCard role={mockSystemImmutableRole} />, { preloadedState: adminState })

    expect(screen.queryByRole('button', { name: /edit/i })).not.toBeInTheDocument()
  })

  it('shows "Edit" button when user has role:update and role is non-immutable', () => {
    renderWithProviders(<RoleCard role={mockCustomRole} />, { preloadedState: adminState })

    expect(screen.getByRole('button', { name: /edit/i })).toBeInTheDocument()
  })

  it('hides "Edit" button when user lacks role:update permission', () => {
    renderWithProviders(<RoleCard role={mockCustomRole} />, { preloadedState: readOnlyState })

    expect(screen.queryByRole('button', { name: /edit/i })).not.toBeInTheDocument()
  })

  it('shows "Delete" button for non-system, non-immutable roles when user has role:delete', () => {
    renderWithProviders(<RoleCard role={mockCustomRole} onDelete={vi.fn()} />, { preloadedState: adminState })

    expect(screen.getByRole('button', { name: /delete/i })).toBeInTheDocument()
  })

  it('hides "Delete" button for system roles', () => {
    renderWithProviders(<RoleCard role={mockSystemImmutableRole} onDelete={vi.fn()} />, { preloadedState: adminState })

    expect(screen.queryByRole('button', { name: /delete/i })).not.toBeInTheDocument()
  })

  it('hides "Delete" button when user lacks role:delete permission', () => {
    renderWithProviders(<RoleCard role={mockCustomRole} onDelete={vi.fn()} />, { preloadedState: readOnlyState })

    expect(screen.queryByRole('button', { name: /delete/i })).not.toBeInTheDocument()
  })

  it('calls onDelete with the role when delete button is clicked', async () => {
    const user = userEvent.setup()
    const handleDelete = vi.fn()

    renderWithProviders(<RoleCard role={mockCustomRole} onDelete={handleDelete} />, { preloadedState: adminState })

    await user.click(screen.getByRole('button', { name: /delete/i }))

    expect(handleDelete).toHaveBeenCalledTimes(1)
    expect(handleDelete).toHaveBeenCalledWith(mockCustomRole)
  })

  it('does not show "View" button for non-immutable roles', () => {
    renderWithProviders(<RoleCard role={mockCustomRole} />, { preloadedState: adminState })

    expect(screen.queryByRole('button', { name: /view/i })).not.toBeInTheDocument()
  })
})
