import { describe, it, expect, vi, beforeEach } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import { renderWithProviders, defaultAuthContext } from '../test-utils'
import { AuthGuard } from '@/components/auth/AuthGuard'

const mockNavigate = vi.fn()

vi.mock('react-router-dom', async () => {
  const actual = await vi.importActual('react-router-dom')
  return {
    ...actual,
    useNavigate: () => mockNavigate,
    useLocation: () => ({ pathname: '/protected' }),
  }
})

describe('AuthGuard', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('renders children when authenticated', () => {
    renderWithProviders(
      <AuthGuard>
        <div data-testid="protected-content">Protected Content</div>
      </AuthGuard>
    )

    expect(screen.getByTestId('protected-content')).toBeInTheDocument()
  })

  it('redirects to homepage when not authenticated', async () => {
    renderWithProviders(
      <AuthGuard>
        <div data-testid="protected-content">Protected Content</div>
      </AuthGuard>,
      {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      }
    )

    await waitFor(() => {
      expect(mockNavigate).toHaveBeenCalledWith('/', {
        state: { from: '/protected' },
        replace: true,
      })
    })

    expect(screen.queryByTestId('protected-content')).not.toBeInTheDocument()
  })

  it('shows loading state when login is in progress', () => {
    renderWithProviders(
      <AuthGuard>
        <div data-testid="protected-content">Protected Content</div>
      </AuthGuard>,
      {
        authContext: {
          ...defaultAuthContext,
          loginInProgress: true,
        },
      }
    )

    expect(screen.getByText(/loading/i)).toBeInTheDocument()
    expect(screen.queryByTestId('protected-content')).not.toBeInTheDocument()
  })

  it('redirects to homepage with error message on auth error', async () => {
    renderWithProviders(
      <AuthGuard>
        <div data-testid="protected-content">Protected Content</div>
      </AuthGuard>,
      {
        authContext: {
          ...defaultAuthContext,
          token: '',
          error: 'Authentication failed',
        },
      }
    )

    await waitFor(() => {
      expect(mockNavigate).toHaveBeenCalledWith('/', {
        state: { authError: 'Your session expired. Please sign in again.' },
        replace: true,
      })
    })
  })

  it('renders custom fallback when provided and not authenticated', () => {
    renderWithProviders(
      <AuthGuard fallback={<div data-testid="custom-fallback">Please login</div>}>
        <div data-testid="protected-content">Protected Content</div>
      </AuthGuard>,
      {
        authContext: {
          ...defaultAuthContext,
          token: '',
        },
      }
    )

    expect(screen.getByTestId('custom-fallback')).toBeInTheDocument()
    expect(screen.queryByTestId('protected-content')).not.toBeInTheDocument()
  })
})
