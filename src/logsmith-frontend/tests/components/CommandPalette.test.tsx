import { describe, it, expect, vi, beforeEach, beforeAll } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { renderWithProviders } from '../test-utils'
import { CommandPalette } from '@/components/command-palette/CommandPalette'

// Mock ResizeObserver and scrollIntoView for cmdk
beforeAll(() => {
  global.ResizeObserver = class ResizeObserver {
    observe() {}
    unobserve() {}
    disconnect() {}
  }
  Element.prototype.scrollIntoView = vi.fn()
})

// Mock useTheme
const mockSetTheme = vi.fn()
vi.mock('@/hooks/useTheme', () => ({
  useTheme: vi.fn(() => ({
    theme: 'system' as const,
    setTheme: mockSetTheme,
    isDark: false,
  })),
}))

const rbacState = {
  permissions: [
    'service:read', 'log:read', 'tenant:read', 'user:read', 'role:read',
    'parser:read', 'tenant:invite', 'tenant:remove_member', 'tenant:update',
    'tenant:delete', 'role:create', 'role:update', 'role:delete',
    'user:manage_roles',
  ],
  roles: ['ADMIN'],
  roleDetails: [],
  allPermissions: [],
  tenantRoles: [],
  status: 'succeeded' as const,
  allPermissionsStatus: 'idle' as const,
  tenantRolesStatus: 'idle' as const,
  error: null,
  lastRefreshedAt: null,
}

describe('CommandPalette', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('does not render dialog by default', () => {
    renderWithProviders(<CommandPalette />, { preloadedState: { rbac: rbacState } })

    expect(screen.queryByPlaceholderText('Type a command or search...')).not.toBeInTheDocument()
  })

  it('opens on Ctrl+K', async () => {
    const user = userEvent.setup()

    renderWithProviders(<CommandPalette />, { preloadedState: { rbac: rbacState } })

    await user.keyboard('{Control>}k{/Control}')

    await waitFor(() => {
      expect(screen.getByPlaceholderText('Type a command or search...')).toBeInTheDocument()
    })
  })

  it('shows navigation routes when open', async () => {
    const user = userEvent.setup()

    renderWithProviders(<CommandPalette />, { preloadedState: { rbac: rbacState } })

    await user.keyboard('{Control>}k{/Control}')

    await waitFor(() => {
      expect(screen.getByText('Dashboard')).toBeInTheDocument()
      expect(screen.getByText('Logs')).toBeInTheDocument()
      expect(screen.getByText('General')).toBeInTheDocument()
      expect(screen.getByText('Team')).toBeInTheDocument()
      expect(screen.getByText('Roles')).toBeInTheDocument()
      expect(screen.getByText('Profile')).toBeInTheDocument()
    })
  })

  it('shows action commands when open', async () => {
    const user = userEvent.setup()

    renderWithProviders(<CommandPalette />, { preloadedState: { rbac: rbacState } })

    await user.keyboard('{Control>}k{/Control}')

    await waitFor(() => {
      expect(screen.getByText('Toggle Theme')).toBeInTheDocument()
      expect(screen.getByText('Cycle Theme (Light / Dark / System)')).toBeInTheDocument()
    })
  })

  it('shows empty state when no results match', async () => {
    const user = userEvent.setup()

    renderWithProviders(<CommandPalette />, { preloadedState: { rbac: rbacState } })

    await user.keyboard('{Control>}k{/Control}')

    await waitFor(() => {
      expect(screen.getByPlaceholderText('Type a command or search...')).toBeInTheDocument()
    })

    const input = screen.getByPlaceholderText('Type a command or search...')
    await user.type(input, 'zzzznonexistent')

    await waitFor(() => {
      expect(screen.getByText('No results found.')).toBeInTheDocument()
    })
  })

  it('closes when Escape is pressed', async () => {
    const user = userEvent.setup()

    renderWithProviders(<CommandPalette />, { preloadedState: { rbac: rbacState } })

    await user.keyboard('{Control>}k{/Control}')

    await waitFor(() => {
      expect(screen.getByPlaceholderText('Type a command or search...')).toBeInTheDocument()
    })

    await user.keyboard('{Escape}')

    await waitFor(() => {
      expect(screen.queryByPlaceholderText('Type a command or search...')).not.toBeInTheDocument()
    })
  })

  it('toggles open/closed on repeated Ctrl+K', async () => {
    const user = userEvent.setup()

    renderWithProviders(<CommandPalette />, { preloadedState: { rbac: rbacState } })

    // Open
    await user.keyboard('{Control>}k{/Control}')
    await waitFor(() => {
      expect(screen.getByPlaceholderText('Type a command or search...')).toBeInTheDocument()
    })

    // Close
    await user.keyboard('{Control>}k{/Control}')
    await waitFor(() => {
      expect(screen.queryByPlaceholderText('Type a command or search...')).not.toBeInTheDocument()
    })
  })
})
