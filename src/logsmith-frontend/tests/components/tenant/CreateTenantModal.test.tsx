import { describe, it, expect, vi, beforeEach } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { renderWithProviders } from '../../test-utils'
import { CreateTenantModal } from '@/components/tenant/CreateTenantModal'
import { server } from '../../mocks/server'
import { mockTenants } from '../../mocks/handlers'

describe('CreateTenantModal', () => {
  const defaultProps = {
    open: true,
    onOpenChange: vi.fn(),
    onSuccess: vi.fn(),
  }

  beforeEach(() => {
    vi.clearAllMocks()
  })

  describe('rendering', () => {
    it('renders modal when open', () => {
      renderWithProviders(<CreateTenantModal {...defaultProps} />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      expect(screen.getByRole('dialog')).toBeInTheDocument()
      expect(screen.getByText('Create Organization')).toBeInTheDocument()
    })

    it('does not render when closed', () => {
      renderWithProviders(
        <CreateTenantModal {...defaultProps} open={false} />,
        {
          preloadedState: {
            tenant: {
              tenants: mockTenants,
              currentTenant: mockTenants[0],
              status: 'succeeded',
              error: null,
            },
          },
        }
      )

      expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    })

    it('renders name input field', () => {
      renderWithProviders(<CreateTenantModal {...defaultProps} />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      expect(screen.getByLabelText(/name/i)).toBeInTheDocument()
    })

    it('renders submit button', () => {
      renderWithProviders(<CreateTenantModal {...defaultProps} />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      expect(screen.getByRole('button', { name: /create/i })).toBeInTheDocument()
    })

    it('renders cancel button', () => {
      renderWithProviders(<CreateTenantModal {...defaultProps} />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      expect(screen.getByRole('button', { name: /cancel/i })).toBeInTheDocument()
    })
  })

  describe('validation', () => {
    it('shows error for short name', async () => {
      const user = userEvent.setup()

      renderWithProviders(<CreateTenantModal {...defaultProps} />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      const nameInput = screen.getByLabelText(/name/i)
      await user.type(nameInput, 'A')

      const submitButton = screen.getByRole('button', { name: /create/i })
      await user.click(submitButton)

      await waitFor(() => {
        expect(screen.getByText(/name must be at least 2 characters/i)).toBeInTheDocument()
      })
    })

    it('shows error for long name', async () => {
      const user = userEvent.setup()

      renderWithProviders(<CreateTenantModal {...defaultProps} />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      const nameInput = screen.getByLabelText(/name/i)
      const longName = 'A'.repeat(101)
      await user.type(nameInput, longName)

      const submitButton = screen.getByRole('button', { name: /create/i })
      await user.click(submitButton)

      await waitFor(() => {
        expect(screen.getByText(/name must be 100 characters or less/i)).toBeInTheDocument()
      })
    })
  })

  describe('form submission', () => {
    it('calls createTenant API on valid submission', async () => {
      const user = userEvent.setup()
      let apiCalled = false

      server.use(
        http.post('/api/tenants', async () => {
          apiCalled = true
          return HttpResponse.json(
            {
              id: 'new-tenant-id',
              keycloakOrgId: 'kc-org-new',
              name: 'New Organization',
              alias: 'new-organization',
              domains: [],
            },
            { status: 201 }
          )
        })
      )

      renderWithProviders(<CreateTenantModal {...defaultProps} />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      const nameInput = screen.getByLabelText(/name/i)
      await user.type(nameInput, 'New Organization')

      const submitButton = screen.getByRole('button', { name: /create/i })
      await user.click(submitButton)

      await waitFor(() => {
        expect(apiCalled).toBe(true)
      })
    })

    it('calls onSuccess with created tenant', async () => {
      const user = userEvent.setup()
      const onSuccess = vi.fn()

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

      renderWithProviders(
        <CreateTenantModal {...defaultProps} onSuccess={onSuccess} />,
        {
          preloadedState: {
            tenant: {
              tenants: mockTenants,
              currentTenant: mockTenants[0],
              status: 'succeeded',
              error: null,
            },
          },
        }
      )

      const nameInput = screen.getByLabelText(/name/i)
      await user.type(nameInput, 'New Organization')

      const submitButton = screen.getByRole('button', { name: /create/i })
      await user.click(submitButton)

      await waitFor(() => {
        expect(onSuccess).toHaveBeenCalledWith(createdTenant)
      })
    })

    it('closes modal on successful creation', async () => {
      const user = userEvent.setup()
      const onOpenChange = vi.fn()

      server.use(
        http.post('/api/tenants', async () => {
          return HttpResponse.json(
            {
              id: 'new-tenant-id',
              keycloakOrgId: 'kc-org-new',
              name: 'New Organization',
              alias: 'new-organization',
              domains: [],
            },
            { status: 201 }
          )
        })
      )

      renderWithProviders(
        <CreateTenantModal {...defaultProps} onOpenChange={onOpenChange} />,
        {
          preloadedState: {
            tenant: {
              tenants: mockTenants,
              currentTenant: mockTenants[0],
              status: 'succeeded',
              error: null,
            },
          },
        }
      )

      const nameInput = screen.getByLabelText(/name/i)
      await user.type(nameInput, 'New Organization')

      const submitButton = screen.getByRole('button', { name: /create/i })
      await user.click(submitButton)

      await waitFor(() => {
        expect(onOpenChange).toHaveBeenCalledWith(false)
      })
    })

    it('shows error message on API failure', async () => {
      const user = userEvent.setup()

      server.use(
        http.post('/api/tenants', async () => {
          return HttpResponse.json(
            { message: 'Organization name already exists' },
            { status: 400 }
          )
        })
      )

      renderWithProviders(<CreateTenantModal {...defaultProps} />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      const nameInput = screen.getByLabelText(/name/i)
      await user.type(nameInput, 'Existing Organization')

      const submitButton = screen.getByRole('button', { name: /create/i })
      await user.click(submitButton)

      await waitFor(() => {
        expect(screen.getByRole('alert')).toBeInTheDocument()
      })
    })

    it('disables submit button while loading', async () => {
      const user = userEvent.setup()

      server.use(
        http.post('/api/tenants', async () => {
          // Delay response to simulate loading
          await new Promise((resolve) => setTimeout(resolve, 100))
          return HttpResponse.json(
            {
              id: 'new-tenant-id',
              keycloakOrgId: 'kc-org-new',
              name: 'New Organization',
              alias: 'new-organization',
              domains: [],
            },
            { status: 201 }
          )
        })
      )

      renderWithProviders(<CreateTenantModal {...defaultProps} />, {
        preloadedState: {
          tenant: {
            tenants: mockTenants,
            currentTenant: mockTenants[0],
            status: 'succeeded',
            error: null,
          },
        },
      })

      const nameInput = screen.getByLabelText(/name/i)
      await user.type(nameInput, 'New Organization')

      const submitButton = screen.getByRole('button', { name: /create/i })
      await user.click(submitButton)

      await waitFor(() => {
        expect(submitButton).toBeDisabled()
      })
    })
  })

  describe('modal behavior', () => {
    it('calls onOpenChange when closed via cancel button', async () => {
      const user = userEvent.setup()
      const onOpenChange = vi.fn()

      renderWithProviders(
        <CreateTenantModal {...defaultProps} onOpenChange={onOpenChange} />,
        {
          preloadedState: {
            tenant: {
              tenants: mockTenants,
              currentTenant: mockTenants[0],
              status: 'succeeded',
              error: null,
            },
          },
        }
      )

      const cancelButton = screen.getByRole('button', { name: /cancel/i })
      await user.click(cancelButton)

      expect(onOpenChange).toHaveBeenCalledWith(false)
    })

    it('resets form when reopened', async () => {
      const user = userEvent.setup()
      const onOpenChange = vi.fn()

      const { rerender } = renderWithProviders(
        <CreateTenantModal {...defaultProps} onOpenChange={onOpenChange} />,
        {
          preloadedState: {
            tenant: {
              tenants: mockTenants,
              currentTenant: mockTenants[0],
              status: 'succeeded',
              error: null,
            },
          },
        }
      )

      // Type something in the name field
      const nameInput = screen.getByLabelText(/name/i)
      await user.type(nameInput, 'Test Organization')
      expect(nameInput).toHaveValue('Test Organization')

      // Close and reopen modal
      rerender(
        <CreateTenantModal {...defaultProps} open={false} onOpenChange={onOpenChange} />
      )

      rerender(
        <CreateTenantModal {...defaultProps} open={true} onOpenChange={onOpenChange} />
      )

      await waitFor(() => {
        const reopenedNameInput = screen.getByLabelText(/name/i)
        expect(reopenedNameInput).toHaveValue('')
      })
    })
  })
})
