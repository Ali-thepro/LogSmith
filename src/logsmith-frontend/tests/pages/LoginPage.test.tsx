import { describe, it, expect, vi, beforeEach } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { renderWithProviders, defaultAuthContext } from '../test-utils'
import { LoginPage } from '@/pages/LoginPage'

const mockNavigate = vi.fn()

vi.mock('react-router-dom', async () => {
  const actual = await vi.importActual('react-router-dom')
  return {
    ...actual,
    useNavigate: () => mockNavigate,
    useLocation: () => ({ pathname: '/login', state: null }),
  }
})

describe('LoginPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('renders login page with branding and form', () => {
    renderWithProviders(<LoginPage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
      },
    })

    expect(screen.getByText(/logsmith/i)).toBeInTheDocument()
    expect(screen.getByText(/sign in to your account/i)).toBeInTheDocument()
    expect(screen.getByLabelText(/email/i)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /sign in/i })).toBeInTheDocument()
  })

  it('shows register link', () => {
    renderWithProviders(<LoginPage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
      },
    })

    expect(screen.getByText(/create one/i)).toBeInTheDocument()
  })

  it('calls logIn with login_hint when form is submitted', async () => {
    const user = userEvent.setup()
    const mockLogIn = vi.fn()

    renderWithProviders(<LoginPage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
        logIn: mockLogIn,
      },
    })

    const emailInput = screen.getByLabelText(/email/i)
    await user.type(emailInput, 'test@example.com')

    const signInButton = screen.getByRole('button', { name: /sign in/i })
    await user.click(signInButton)

    await waitFor(() => {
      expect(mockLogIn).toHaveBeenCalledWith(undefined, { login_hint: 'test@example.com' })
    })
  })

  it('shows loading state when login is in progress', () => {
    renderWithProviders(<LoginPage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
        loginInProgress: true,
      },
    })

    expect(screen.getByText(/signing in/i)).toBeInTheDocument()
  })

  it('redirects to home when already authenticated', async () => {
    renderWithProviders(<LoginPage />, {
      authContext: defaultAuthContext,
    })

    await waitFor(() => {
      expect(mockNavigate).toHaveBeenCalledWith('/', { replace: true })
    })
  })

  it('validates email field', async () => {
    const user = userEvent.setup()

    renderWithProviders(<LoginPage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
      },
    })

    // Submit without email
    const signInButton = screen.getByRole('button', { name: /sign in/i })
    await user.click(signInButton)

    await waitFor(() => {
      expect(screen.getByText(/please enter a valid email/i)).toBeInTheDocument()
    })
  })

  it('renders theme toggle', () => {
    renderWithProviders(<LoginPage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
      },
    })

    expect(screen.getByLabelText(/toggle theme/i)).toBeInTheDocument()
  })
})
