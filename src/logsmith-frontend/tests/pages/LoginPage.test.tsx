import { describe, it, expect, vi, beforeEach } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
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

  it('shows loading spinner while redirecting', () => {
    renderWithProviders(<LoginPage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
      },
    })

    expect(screen.getByText(/redirecting to sign in/i)).toBeInTheDocument()
  })

  it('calls logIn on mount when not authenticated', async () => {
    const mockLogIn = vi.fn()

    renderWithProviders(<LoginPage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
        logIn: mockLogIn,
      },
    })

    await waitFor(() => {
      expect(mockLogIn).toHaveBeenCalled()
    })
  })

  it('does not call logIn when login is already in progress', () => {
    const mockLogIn = vi.fn()

    renderWithProviders(<LoginPage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
        loginInProgress: true,
        logIn: mockLogIn,
      },
    })

    expect(mockLogIn).not.toHaveBeenCalled()
  })

  it('redirects to dashboard when already authenticated', async () => {
    renderWithProviders(<LoginPage />, {
      authContext: defaultAuthContext,
    })

    await waitFor(() => {
      expect(mockNavigate).toHaveBeenCalledWith('/dashboard', { replace: true })
    })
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
})
