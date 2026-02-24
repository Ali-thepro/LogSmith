import { describe, it, expect, vi, beforeEach } from 'vitest'
import { screen, waitFor, within, fireEvent } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { renderWithProviders } from '../test-utils'
import { TenantSwitcher } from '@/components/tenant/TenantSwitcher'
import { SidebarProvider } from '@/components/ui/sidebar'
import { mockTenants } from '../mocks/handlers'
import { server } from '../mocks/server'

// Polyfill scrollIntoView for jsdom (cmdk calls it internally)
Element.prototype.scrollIntoView = vi.fn()

// Mock @tanstack/react-virtual since useVirtualizer doesn't render in jsdom
vi.mock('@tanstack/react-virtual', () => ({
  useVirtualizer: ({ count }: { count: number }) => ({
    getVirtualItems: () =>
      Array.from({ length: count }, (_, i) => ({
        index: i,
        start: i * 35,
        size: 35,
        key: i,
      })),
    getTotalSize: () => count * 35,
    scrollToIndex: vi.fn(),
  }),
}))

function WrappedTenantSwitcher(props: { allowCreate?: boolean }) {
  return (
    <SidebarProvider>
      <TenantSwitcher {...props} />
    </SidebarProvider>
  )
}

describe('TenantSwitcher', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  describe('rendering', () => {
    it('displays current tenant name', () => {
      renderWithProviders(<WrappedTenantSwitcher />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      expect(screen.getByText(mockTenants[0].name)).toBeInTheDocument()
    })

    it('does not render when no tenant selected', () => {
      renderWithProviders(<WrappedTenantSwitcher />, {
        preloadedState: {
          tenant: {
            tenants: [],
            currentTenant: null,
            status: 'idle',
            error: null,
          },
        },
      })

      expect(screen.queryByRole('combobox')).not.toBeInTheDocument()
    })

    it('does not show dropdown trigger when only one tenant and allowCreate is false', () => {
      renderWithProviders(<WrappedTenantSwitcher allowCreate={false} />, {
        preloadedState: {
          tenant: {
            tenants: [mockTenants[0]],
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      expect(screen.getByText(mockTenants[0].name)).toBeInTheDocument()
      expect(screen.queryByRole('combobox')).not.toBeInTheDocument()
    })
  })

  describe('combobox behavior', () => {
    it('uses combobox trigger for tenant selection', () => {
      renderWithProviders(<WrappedTenantSwitcher />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      expect(screen.getByRole('combobox')).toBeInTheDocument()
    })

    it('opens popover with search input on click', async () => {
      const user = userEvent.setup()

      renderWithProviders(<WrappedTenantSwitcher />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      await user.click(screen.getByRole('combobox'))

      await waitFor(() => {
        expect(screen.getByPlaceholderText('Search organizations...')).toBeInTheDocument()
        expect(screen.getByRole('listbox')).toBeInTheDocument()
      })
    })

    it('filters tenants when typing in search input', async () => {
      const user = userEvent.setup()

      renderWithProviders(<WrappedTenantSwitcher />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      await user.click(screen.getByRole('combobox'))

      await waitFor(() => {
        expect(screen.getByPlaceholderText('Search organizations...')).toBeInTheDocument()
      })

      await user.type(screen.getByPlaceholderText('Search organizations...'), 'Two')

      await waitFor(() => {
        const listbox = screen.getByRole('listbox')
        const options = within(listbox).getAllByRole('option')
        const tenantOptions = options.filter(
          (opt) => !opt.textContent?.includes('Create Organization')
        )
        expect(tenantOptions).toHaveLength(1)
        expect(tenantOptions[0]).toHaveTextContent('Tenant Two')
      })
    })

    it('switches tenant when another tenant is selected', async () => {
      const user = userEvent.setup()

      const { store } = renderWithProviders(<WrappedTenantSwitcher />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      await user.click(screen.getByRole('combobox'))

      await waitFor(() => {
        expect(screen.getByRole('listbox')).toBeInTheDocument()
      })

      const listbox = screen.getByRole('listbox')
      const tenantTwoOption = within(listbox).getByText(mockTenants[1].name)
      await user.click(tenantTwoOption)

      await waitFor(() => {
        expect(store.getState().tenant.currentTenant).toEqual(mockTenants[1])
      })
    })

    it('shows checkmark next to current tenant', async () => {
      const user = userEvent.setup()

      renderWithProviders(<WrappedTenantSwitcher />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      await user.click(screen.getByRole('combobox'))

      await waitFor(() => {
        expect(screen.getByRole('listbox')).toBeInTheDocument()
      })

      const listbox = screen.getByRole('listbox')
      const currentTenantOption = within(listbox).getByRole('option', {
        name: new RegExp(mockTenants[0].name),
      })
      expect(currentTenantOption).toHaveAttribute('aria-selected', 'true')
    })
  })

  describe('create organization', () => {
    it('shows "Create Organization" option at bottom', async () => {
      const user = userEvent.setup()

      renderWithProviders(<WrappedTenantSwitcher />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      await user.click(screen.getByRole('combobox'))

      await waitFor(() => {
        expect(screen.getByText(/create organization/i)).toBeInTheDocument()
      })
    })

    it('opens CreateTenantModal when "Create Organization" is clicked', async () => {
      const user = userEvent.setup()

      renderWithProviders(<WrappedTenantSwitcher />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      await user.click(screen.getByRole('combobox'))

      const createOption = await screen.findByText(/create organization/i)
      await user.click(createOption)

      await waitFor(() => {
        expect(screen.getByRole('dialog')).toBeInTheDocument()
      })
    })

    it('switches to newly created tenant after creation', async () => {
      const user = userEvent.setup()

      const createdTenant = {
        id: 'new-tenant-id',
        keycloakOrgId: 'kc-org-new',
        name: 'New Organization',
        alias: 'new-organization',
        domains: [],
      }

      server.use(
        http.post('/api/tenants', async () => {
          return HttpResponse.json(createdTenant, { status: 201 })
        })
      )

      const { store } = renderWithProviders(<WrappedTenantSwitcher />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      // Open combobox
      await user.click(screen.getByRole('combobox'))

      // Click Create Organization in footer
      const createOption = await screen.findByText(/create organization/i)
      await user.click(createOption)

      // Wait for modal dialog to appear
      const dialog = await screen.findByRole('dialog')

      // Type in name input scoped to the dialog
      const nameInput = within(dialog).getByLabelText(/name/i)
      await user.clear(nameInput)
      await user.type(nameInput, 'New Organization')

      // Submit form
      const form = dialog.querySelector('form')!
      fireEvent.submit(form)

      await waitFor(() => {
        expect(store.getState().tenant.currentTenant).toEqual(createdTenant)
      }, { timeout: 3000 })
    })

    it('does not show "Create Organization" when allowCreate is false', async () => {
      const user = userEvent.setup()

      renderWithProviders(<WrappedTenantSwitcher allowCreate={false} />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      await user.click(screen.getByRole('combobox'))

      await waitFor(() => {
        expect(screen.getByRole('listbox')).toBeInTheDocument()
      })

      expect(screen.queryByText(/create organization/i)).not.toBeInTheDocument()
    })
  })
})
