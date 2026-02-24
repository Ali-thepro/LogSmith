import { describe, it, expect, vi } from 'vitest'
import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { renderWithProviders, defaultAuthContext } from '../test-utils'
import { HomePage } from '@/pages/HomePage'

describe('HomePage (public landing page)', () => {
  it('renders branding', () => {
    renderWithProviders(<HomePage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
      },
    })

    expect(screen.getByText('LogSmith')).toBeInTheDocument()
  })

  it('renders hero section with heading and description', () => {
    renderWithProviders(<HomePage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
      },
    })

    expect(screen.getByRole('heading', { level: 1, name: /log ingestion, simplified/i })).toBeInTheDocument()
    expect(screen.getByText(/multi-tenant log ingestion/i)).toBeInTheDocument()
  })

  it('shows Login and Sign Up buttons when unauthenticated', () => {
    renderWithProviders(<HomePage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
      },
    })

    const loginButtons = screen.getAllByRole('button', { name: /log in/i })
    expect(loginButtons.length).toBeGreaterThanOrEqual(1)

    const signUpLinks = screen.getAllByRole('link', { name: /sign up/i })
    expect(signUpLinks.length).toBeGreaterThanOrEqual(1)
  })

  it('Login button calls logIn with no arguments', async () => {
    const user = userEvent.setup()
    const mockLogIn = vi.fn()

    renderWithProviders(<HomePage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
        logIn: mockLogIn,
      },
    })

    const loginButtons = screen.getAllByRole('button', { name: /log in/i })
    await user.click(loginButtons[0])

    expect(mockLogIn).toHaveBeenCalled()
  })

  it('Sign Up links to /register', () => {
    renderWithProviders(<HomePage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
      },
    })

    const signUpLinks = screen.getAllByRole('link', { name: /sign up/i })
    expect(signUpLinks[0]).toHaveAttribute('href', '/register')
  })

  it('shows "Go to Dashboard" when authenticated', () => {
    renderWithProviders(<HomePage />, {
      authContext: defaultAuthContext,
    })

    const dashboardLinks = screen.getAllByRole('link', { name: /go to dashboard/i })
    expect(dashboardLinks.length).toBeGreaterThanOrEqual(1)
    expect(dashboardLinks[0]).toHaveAttribute('href', '/dashboard')
  })

  it('renders theme toggle', () => {
    renderWithProviders(<HomePage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
      },
    })

    const toggleButtons = screen.getAllByLabelText(/toggle theme/i)
    expect(toggleButtons.length).toBeGreaterThanOrEqual(1)
  })

  it('renders feature cards', () => {
    renderWithProviders(<HomePage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
      },
    })

    expect(screen.getByText('Real-Time Ingestion')).toBeInTheDocument()
    expect(screen.getByText('Multi-Tenant')).toBeInTheDocument()
    expect(screen.getByText('Secure by Default')).toBeInTheDocument()
  })

  it('renders Get Started link to /register', () => {
    renderWithProviders(<HomePage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
      },
    })

    const getStartedLink = screen.getByRole('link', { name: /get started/i })
    expect(getStartedLink).toHaveAttribute('href', '/register')
  })

  it('renders footer', () => {
    renderWithProviders(<HomePage />, {
      authContext: {
        ...defaultAuthContext,
        token: '',
      },
    })

    expect(screen.getByText(/logsmith\. all rights reserved/i)).toBeInTheDocument()
  })
})
