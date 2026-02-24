import { describe, it, expect, vi, beforeEach } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { renderWithProviders, defaultAuthContext } from '../test-utils'
import { RegisterPage } from '@/pages/RegisterPage'
import { server } from '../mocks/server'
import { http, HttpResponse } from 'msw'

const mockNavigate = vi.fn()

vi.mock('react-router-dom', async () => {
  const actual = await vi.importActual('react-router-dom')
  return {
    ...actual,
    useNavigate: () => mockNavigate,
  }
})

describe('RegisterPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  describe('rendering', () => {
    it('renders all form fields', () => {
      renderWithProviders(<RegisterPage />, {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      })

      expect(screen.getByLabelText(/email/i)).toBeInTheDocument()
      expect(screen.getByLabelText(/^password$/i)).toBeInTheDocument()
      expect(screen.getByLabelText(/confirm password/i)).toBeInTheDocument()
      expect(screen.getByLabelText(/first name/i)).toBeInTheDocument()
      expect(screen.getByLabelText(/last name/i)).toBeInTheDocument()
      expect(screen.getByLabelText(/organization name/i)).toBeInTheDocument()
    })

    it('renders submit button', () => {
      renderWithProviders(<RegisterPage />, {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      })

      expect(screen.getByRole('button', { name: /create account/i })).toBeInTheDocument()
    })

    it('renders link to login page', () => {
      renderWithProviders(<RegisterPage />, {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      })

      expect(screen.getByRole('link', { name: /sign in/i })).toBeInTheDocument()
      expect(screen.getByRole('link', { name: /sign in/i })).toHaveAttribute('href', '/login')
    })

    it('renders page title', () => {
      renderWithProviders(<RegisterPage />, {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      })

      expect(screen.getByText(/create an account/i)).toBeInTheDocument()
    })
  })

  describe('validation', () => {
    it('shows error for invalid email on submit', async () => {
      const user = userEvent.setup()
      renderWithProviders(<RegisterPage />, {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      })

      await user.type(screen.getByLabelText(/email/i), 'invalid-email')
      await user.type(screen.getByLabelText(/^password$/i), 'password123')
      await user.type(screen.getByLabelText(/confirm password/i), 'password123')
      await user.type(screen.getByLabelText(/first name/i), 'John')
      await user.type(screen.getByLabelText(/last name/i), 'Doe')
      await user.type(screen.getByLabelText(/organization name/i), 'My Organization')
      await user.click(screen.getByRole('button', { name: /create account/i }))

      await waitFor(() => {
        expect(screen.getByText(/invalid email address/i)).toBeInTheDocument()
      })
    })

    it('shows error for short password', async () => {
      const user = userEvent.setup()
      renderWithProviders(<RegisterPage />, {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      })

      await user.type(screen.getByLabelText(/email/i), 'test@example.com')
      await user.type(screen.getByLabelText(/^password$/i), 'short')
      await user.type(screen.getByLabelText(/confirm password/i), 'short')
      await user.type(screen.getByLabelText(/first name/i), 'John')
      await user.type(screen.getByLabelText(/last name/i), 'Doe')
      await user.type(screen.getByLabelText(/organization name/i), 'My Organization')
      await user.click(screen.getByRole('button', { name: /create account/i }))

      await waitFor(() => {
        expect(screen.getByText(/password must be at least 8 characters/i)).toBeInTheDocument()
      })
    })

    it('shows error for mismatched passwords', async () => {
      const user = userEvent.setup()
      renderWithProviders(<RegisterPage />, {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      })

      await user.type(screen.getByLabelText(/email/i), 'test@example.com')
      await user.type(screen.getByLabelText(/^password$/i), 'password123')
      await user.type(screen.getByLabelText(/confirm password/i), 'different123')
      await user.type(screen.getByLabelText(/first name/i), 'John')
      await user.type(screen.getByLabelText(/last name/i), 'Doe')
      await user.type(screen.getByLabelText(/organization name/i), 'My Organization')
      await user.click(screen.getByRole('button', { name: /create account/i }))

      await waitFor(() => {
        expect(screen.getByText(/passwords do not match/i)).toBeInTheDocument()
      })
    })

    it('shows error for missing first name', async () => {
      const user = userEvent.setup()
      renderWithProviders(<RegisterPage />, {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      })

      await user.type(screen.getByLabelText(/email/i), 'test@example.com')
      await user.type(screen.getByLabelText(/^password$/i), 'password123')
      await user.type(screen.getByLabelText(/confirm password/i), 'password123')
      // Skip first name
      await user.type(screen.getByLabelText(/last name/i), 'Doe')
      await user.type(screen.getByLabelText(/organization name/i), 'My Organization')
      await user.click(screen.getByRole('button', { name: /create account/i }))

      await waitFor(() => {
        expect(screen.getByText(/first name is required/i)).toBeInTheDocument()
      })
    })

    it('shows error for missing last name', async () => {
      const user = userEvent.setup()
      renderWithProviders(<RegisterPage />, {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      })

      await user.type(screen.getByLabelText(/email/i), 'test@example.com')
      await user.type(screen.getByLabelText(/^password$/i), 'password123')
      await user.type(screen.getByLabelText(/confirm password/i), 'password123')
      await user.type(screen.getByLabelText(/first name/i), 'John')
      // Skip last name
      await user.type(screen.getByLabelText(/organization name/i), 'My Organization')
      await user.click(screen.getByRole('button', { name: /create account/i }))

      await waitFor(() => {
        expect(screen.getByText(/last name is required/i)).toBeInTheDocument()
      })
    })

    it('shows error for short organization name', async () => {
      const user = userEvent.setup()
      renderWithProviders(<RegisterPage />, {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      })

      await user.type(screen.getByLabelText(/email/i), 'test@example.com')
      await user.type(screen.getByLabelText(/^password$/i), 'password123')
      await user.type(screen.getByLabelText(/confirm password/i), 'password123')
      await user.type(screen.getByLabelText(/first name/i), 'John')
      await user.type(screen.getByLabelText(/last name/i), 'Doe')
      await user.type(screen.getByLabelText(/organization name/i), 'A')
      await user.click(screen.getByRole('button', { name: /create account/i }))

      await waitFor(() => {
        expect(screen.getByText(/organization name must be at least 2 characters/i)).toBeInTheDocument()
      })
    })
  })

  describe('form submission', () => {
    it('calls register API on valid submission', { timeout: 15000 }, async () => {
      const user = userEvent.setup()
      let requestBody: Record<string, unknown> | null = null

      server.use(
        http.post('/api/auth/register', async ({ request }) => {
          requestBody = (await request.json()) as Record<string, unknown>
          return HttpResponse.json({
            userId: 'new-user-id',
            email: requestBody.email,
            tenantId: 'new-tenant-id',
            tenantName: requestBody.tenantName,
            tenantAlias: 'my-organization',
            message: 'Registration successful',
          }, { status: 201 })
        })
      )

      renderWithProviders(<RegisterPage />, {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      })

      await user.type(screen.getByLabelText(/email/i), 'test@example.com')
      await user.type(screen.getByLabelText(/^password$/i), 'password123')
      await user.type(screen.getByLabelText(/confirm password/i), 'password123')
      await user.type(screen.getByLabelText(/first name/i), 'John')
      await user.type(screen.getByLabelText(/last name/i), 'Doe')
      await user.type(screen.getByLabelText(/organization name/i), 'My Organization')
      await user.click(screen.getByRole('button', { name: /create account/i }))

      await waitFor(() => {
        expect(requestBody).not.toBeNull()
        expect(requestBody?.email).toBe('test@example.com')
        expect(requestBody?.firstName).toBe('John')
        expect(requestBody?.lastName).toBe('Doe')
        expect(requestBody?.tenantName).toBe('My Organization')
      })
    })

    it('shows success message on successful registration', async () => {
      const user = userEvent.setup()

      server.use(
        http.post('/api/auth/register', async ({ request }) => {
          const body = (await request.json()) as Record<string, unknown>
          return HttpResponse.json({
            userId: 'new-user-id',
            email: body.email,
            tenantId: 'new-tenant-id',
            tenantName: body.tenantName,
            tenantAlias: 'my-organization',
            message: 'Registration successful',
          }, { status: 201 })
        })
      )

      renderWithProviders(<RegisterPage />, {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      })

      await user.type(screen.getByLabelText(/email/i), 'test@example.com')
      await user.type(screen.getByLabelText(/^password$/i), 'password123')
      await user.type(screen.getByLabelText(/confirm password/i), 'password123')
      await user.type(screen.getByLabelText(/first name/i), 'John')
      await user.type(screen.getByLabelText(/last name/i), 'Doe')
      await user.type(screen.getByLabelText(/organization name/i), 'My Organization')
      await user.click(screen.getByRole('button', { name: /create account/i }))

      await waitFor(() => {
        expect(screen.getByText(/registration successful/i)).toBeInTheDocument()
      })
    })

    it('disables submit button while loading', async () => {
      const user = userEvent.setup()

      server.use(
        http.post('/api/auth/register', async () => {
          // Delay response to simulate loading
          await new Promise((resolve) => setTimeout(resolve, 100))
          return HttpResponse.json({
            userId: 'new-user-id',
            email: 'test@example.com',
            tenantId: 'new-tenant-id',
            tenantName: 'My Organization',
            tenantAlias: 'my-organization',
            message: 'Registration successful',
          }, { status: 201 })
        })
      )

      renderWithProviders(<RegisterPage />, {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      })

      await user.type(screen.getByLabelText(/email/i), 'test@example.com')
      await user.type(screen.getByLabelText(/^password$/i), 'password123')
      await user.type(screen.getByLabelText(/confirm password/i), 'password123')
      await user.type(screen.getByLabelText(/first name/i), 'John')
      await user.type(screen.getByLabelText(/last name/i), 'Doe')
      await user.type(screen.getByLabelText(/organization name/i), 'My Organization')

      const submitButton = screen.getByRole('button', { name: /create account/i })
      await user.click(submitButton)

      // Button should be disabled while loading
      expect(submitButton).toBeDisabled()
      expect(screen.getByText(/creating account/i)).toBeInTheDocument()

      // Wait for submission to complete
      await waitFor(() => {
        expect(screen.getByText(/registration successful/i)).toBeInTheDocument()
      })
    })

    it('shows API error message on failure', async () => {
      const user = userEvent.setup()

      server.use(
        http.post('/api/auth/register', () => {
          return HttpResponse.json({
            message: 'Email already exists',
          }, { status: 400 })
        })
      )

      renderWithProviders(<RegisterPage />, {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      })

      await user.type(screen.getByLabelText(/email/i), 'test@example.com')
      await user.type(screen.getByLabelText(/^password$/i), 'password123')
      await user.type(screen.getByLabelText(/confirm password/i), 'password123')
      await user.type(screen.getByLabelText(/first name/i), 'John')
      await user.type(screen.getByLabelText(/last name/i), 'Doe')
      await user.type(screen.getByLabelText(/organization name/i), 'My Organization')
      await user.click(screen.getByRole('button', { name: /create account/i }))

      await waitFor(() => {
        expect(screen.getByText(/email already exists/i)).toBeInTheDocument()
      })
    })
  })

  describe('navigation', () => {
    it('has link to login page', () => {
      renderWithProviders(<RegisterPage />, {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      })

      const loginLink = screen.getByRole('link', { name: /sign in/i })
      expect(loginLink).toBeInTheDocument()
      expect(loginLink).toHaveAttribute('href', '/login')
    })
  })
})
