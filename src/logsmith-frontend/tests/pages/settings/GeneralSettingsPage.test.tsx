import { describe, it, expect } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { renderWithProviders } from '../../test-utils'
import { GeneralSettingsPage } from '@/pages/settings/GeneralSettingsPage'
import { mockTenants } from '../../mocks/handlers'
import { server } from '../../mocks/server'
import { http, HttpResponse } from 'msw'

describe('GeneralSettingsPage', () => {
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
      permissions: ['tenant:read', 'tenant:update', 'tenant:delete'],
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

  it('loads and displays tenant details', async () => {
    renderWithProviders(<GeneralSettingsPage />, {
      preloadedState: defaultState,
    })

    await waitFor(() => {
      expect(screen.getByText('General Settings')).toBeInTheDocument()
    })

    // Form should be populated with tenant name
    await waitFor(() => {
      const nameInput = screen.getByLabelText(/organization name/i)
      expect(nameInput).toHaveValue('Tenant One')
    })
  })

  it('displays existing domains', async () => {
    renderWithProviders(<GeneralSettingsPage />, {
      preloadedState: defaultState,
    })

    await waitFor(() => {
      expect(screen.getByText('tenant-one.example.com')).toBeInTheDocument()
    })
  })

  it('can add a new domain', async () => {
    const user = userEvent.setup()

    renderWithProviders(<GeneralSettingsPage />, {
      preloadedState: defaultState,
    })

    await waitFor(() => {
      expect(screen.getByPlaceholderText('example.com')).toBeInTheDocument()
    })

    const domainInput = screen.getByPlaceholderText('example.com')
    await user.type(domainInput, 'new-domain.com')
    await user.click(screen.getByRole('button', { name: /add/i }))

    expect(screen.getByText('new-domain.com')).toBeInTheDocument()
  })

  it('can remove a domain', async () => {
    const user = userEvent.setup()

    renderWithProviders(<GeneralSettingsPage />, {
      preloadedState: defaultState,
    })

    await waitFor(() => {
      expect(screen.getByText('tenant-one.example.com')).toBeInTheDocument()
    })

    const removeButton = screen.getByRole('button', { name: /remove tenant-one\.example\.com/i })
    await user.click(removeButton)

    expect(screen.queryByText('tenant-one.example.com')).not.toBeInTheDocument()
  })

  it('shows delete confirmation when clicking delete button', async () => {
    const user = userEvent.setup()

    renderWithProviders(<GeneralSettingsPage />, {
      preloadedState: defaultState,
    })

    await waitFor(() => {
      expect(screen.getByText('Danger Zone')).toBeInTheDocument()
    })

    await user.click(screen.getByRole('button', { name: /delete organization/i }))

    expect(screen.getByText(/type.*to confirm/i)).toBeInTheDocument()
  })

  it('shows no organization message when no tenant', async () => {
    renderWithProviders(<GeneralSettingsPage />, {
      preloadedState: {
        ...defaultState,
        tenant: {
          ...defaultState.tenant,
          currentTenant: null,
        },
      },
    })

    await waitFor(() => {
      expect(screen.getByText(/no organization selected/i)).toBeInTheDocument()
    })
  })

  it('handles tenant load failure', async () => {
    server.use(
      http.get('/api/tenants/:id', () => {
        return new HttpResponse(null, { status: 500 })
      })
    )

    renderWithProviders(<GeneralSettingsPage />, {
      preloadedState: defaultState,
    })

    // Should show no org message after load failure
    await waitFor(() => {
      expect(screen.getByText(/no organization selected/i)).toBeInTheDocument()
    })
  })
})
