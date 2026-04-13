import { describe, it, expect, beforeEach } from 'vitest'
import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { renderWithProviders } from '../../test-utils'
import { AppSidebar as Sidebar } from '@/components/layout/Sidebar'
import { SidebarProvider } from '@/components/ui/sidebar'
import { mockTenants } from '../../mocks/handlers'

describe('Sidebar', () => {
  const defaultState = {
    user: {
      data: null,
      status: 'idle' as const,
      error: null,
    },
    tenant: {
      tenants: mockTenants,
      currentTenant: mockTenants[0],
      status: 'succeeded' as const,
      error: null,
    },
    rbac: {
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
    },
  }

  beforeEach(() => {
    localStorage.clear()
  })

  it('renders LogSmith branding', () => {
    renderWithProviders(
      <SidebarProvider>
        <Sidebar />
      </SidebarProvider>,
      { preloadedState: defaultState }
    )

    expect(screen.getByText('LogSmith')).toBeInTheDocument()
  })

  it('renders navigation items', () => {
    renderWithProviders(
      <SidebarProvider>
        <Sidebar />
      </SidebarProvider>,
      { preloadedState: defaultState }
    )

    expect(screen.getByText('Dashboard')).toBeInTheDocument()
    expect(screen.getByText('Selective Retrieval')).toBeInTheDocument()
    expect(screen.getByText('Settings')).toBeInTheDocument()
  })

  it('renders settings sub-navigation when expanded', async () => {
    const user = userEvent.setup()

    renderWithProviders(
      <SidebarProvider>
        <Sidebar />
      </SidebarProvider>,
      { preloadedState: defaultState }
    )

    // Settings group is collapsible - click to open
    const settingsTrigger = screen.getByText('Settings')
    await user.click(settingsTrigger)

    expect(screen.getByText('General')).toBeInTheDocument()
    expect(screen.getByText('Team')).toBeInTheDocument()
    expect(screen.getByText('Profile')).toBeInTheDocument()
  })

  it('renders sidebar with data-slot attribute', () => {
    renderWithProviders(
      <SidebarProvider>
        <Sidebar />
      </SidebarProvider>,
      { preloadedState: defaultState }
    )

    const sidebarElement = document.querySelector('[data-slot="sidebar"]')
    expect(sidebarElement).toBeInTheDocument()
  })

})
