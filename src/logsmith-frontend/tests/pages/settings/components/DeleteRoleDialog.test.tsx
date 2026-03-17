import { describe, it, expect, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { renderWithProviders } from '../../../test-utils'
import { DeleteRoleDialog } from '@/pages/settings/components/DeleteRoleDialog'
import type { PreloadedState } from '../../../test-utils'
import type { RoleResponse } from '@/types'

const mockRole: RoleResponse = {
  id: 'role-2',
  name: 'Custom Editor',
  description: 'Custom role',
  isSystem: false,
  isImmutable: false,
  permissions: [{ id: 'p1', name: 'log:read', description: 'Read logs', category: 'log' }],
  createdAt: '2026-01-01T00:00:00Z',
  updatedAt: '2026-01-01T00:00:00Z',
}

describe('DeleteRoleDialog', () => {
  const defaultState: PreloadedState = {
    rbac: {
      permissions: ['role:delete'],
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

  it('renders dialog with role name when open', () => {
    renderWithProviders(
      <DeleteRoleDialog
        role={mockRole}
        open={true}
        onOpenChange={vi.fn()}
        onConfirm={vi.fn().mockResolvedValue(undefined)}
      />,
      { preloadedState: defaultState }
    )

    // Dialog title is in a heading; the role name appears in the description
    expect(screen.getByRole('heading', { name: /delete role/i })).toBeInTheDocument()
    expect(screen.getByText('Custom Editor')).toBeInTheDocument()
  })

  it('shows "Delete Role" and "Cancel" buttons', () => {
    renderWithProviders(
      <DeleteRoleDialog
        role={mockRole}
        open={true}
        onOpenChange={vi.fn()}
        onConfirm={vi.fn().mockResolvedValue(undefined)}
      />,
      { preloadedState: defaultState }
    )

    expect(screen.getByRole('button', { name: /delete role/i })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /cancel/i })).toBeInTheDocument()
  })

  it('calls onConfirm with role id when "Delete Role" is clicked', async () => {
    const user = userEvent.setup()
    const handleConfirm = vi.fn().mockResolvedValue(undefined)
    const handleOpenChange = vi.fn()

    renderWithProviders(
      <DeleteRoleDialog
        role={mockRole}
        open={true}
        onOpenChange={handleOpenChange}
        onConfirm={handleConfirm}
      />,
      { preloadedState: defaultState }
    )

    await user.click(screen.getByRole('button', { name: /delete role/i }))

    await waitFor(() => {
      expect(handleConfirm).toHaveBeenCalledTimes(1)
      expect(handleConfirm).toHaveBeenCalledWith(mockRole.id)
    })
  })

  it('calls onOpenChange(false) when "Cancel" is clicked', async () => {
    const user = userEvent.setup()
    const handleOpenChange = vi.fn()

    renderWithProviders(
      <DeleteRoleDialog
        role={mockRole}
        open={true}
        onOpenChange={handleOpenChange}
        onConfirm={vi.fn().mockResolvedValue(undefined)}
      />,
      { preloadedState: defaultState }
    )

    await user.click(screen.getByRole('button', { name: /cancel/i }))

    expect(handleOpenChange).toHaveBeenCalledWith(false)
  })

  it('does not render dialog content when closed', () => {
    renderWithProviders(
      <DeleteRoleDialog
        role={mockRole}
        open={false}
        onOpenChange={vi.fn()}
        onConfirm={vi.fn().mockResolvedValue(undefined)}
      />,
      { preloadedState: defaultState }
    )

    expect(screen.queryByText('Delete Role')).not.toBeInTheDocument()
  })

  it('calls onOpenChange(false) after successful confirm', async () => {
    const user = userEvent.setup()
    const handleOpenChange = vi.fn()
    const handleConfirm = vi.fn().mockResolvedValue(undefined)

    renderWithProviders(
      <DeleteRoleDialog
        role={mockRole}
        open={true}
        onOpenChange={handleOpenChange}
        onConfirm={handleConfirm}
      />,
      { preloadedState: defaultState }
    )

    await user.click(screen.getByRole('button', { name: /delete role/i }))

    await waitFor(() => {
      expect(handleOpenChange).toHaveBeenCalledWith(false)
    })
  })

  it('shows role name in the confirmation message', () => {
    renderWithProviders(
      <DeleteRoleDialog
        role={mockRole}
        open={true}
        onOpenChange={vi.fn()}
        onConfirm={vi.fn().mockResolvedValue(undefined)}
      />,
      { preloadedState: defaultState }
    )

    expect(screen.getByText(/users assigned to this role will lose its permissions/i)).toBeInTheDocument()
  })
})
