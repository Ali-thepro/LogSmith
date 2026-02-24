import { describe, it, expect } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import { renderWithProviders } from '../../test-utils'
import { ProfilePage } from '@/pages/settings/ProfilePage'
import { mockUser, mockTenants } from '../../mocks/handlers'

describe('ProfilePage', () => {
  const defaultState = {
    user: {
      data: mockUser,
      status: 'succeeded' as const,
      error: null,
    },
    tenant: {
      tenants: mockTenants,
      currentTenant: mockTenants[0],
      status: 'succeeded' as const,
      error: null,
    },
  }

  it('displays user email as read-only', () => {
    renderWithProviders(<ProfilePage />, {
      preloadedState: defaultState,
    })

    expect(screen.getByText(mockUser.email)).toBeInTheDocument()
  })

  it('displays user display name', () => {
    renderWithProviders(<ProfilePage />, {
      preloadedState: defaultState,
    })

    expect(screen.getByText(mockUser.displayName)).toBeInTheDocument()
  })

  it('populates edit form with user first and last name', () => {
    renderWithProviders(<ProfilePage />, {
      preloadedState: defaultState,
    })

    expect(screen.getByLabelText(/first name/i)).toHaveValue(mockUser.firstName)
    expect(screen.getByLabelText(/last name/i)).toHaveValue(mockUser.lastName)
  })

  it('has save changes button', () => {
    renderWithProviders(<ProfilePage />, {
      preloadedState: defaultState,
    })

    expect(screen.getByRole('button', { name: /save changes/i })).toBeInTheDocument()
  })

  it('displays user organizations after loading', async () => {
    renderWithProviders(<ProfilePage />, {
      preloadedState: defaultState,
    })

    await waitFor(() => {
      expect(screen.getByText('Tenant One')).toBeInTheDocument()
      expect(screen.getByText('Tenant Two')).toBeInTheDocument()
    })
  })

  it('renders loading skeleton when no user', () => {
    renderWithProviders(<ProfilePage />, {
      preloadedState: {
        ...defaultState,
        user: {
          data: null,
          status: 'loading' as const,
          error: null,
        },
      },
    })

    // Should not crash, should show loading state
    expect(screen.queryByLabelText(/first name/i)).not.toBeInTheDocument()
  })

  it('renders profile heading', () => {
    renderWithProviders(<ProfilePage />, {
      preloadedState: defaultState,
    })

    expect(screen.getByRole('heading', { name: /^profile$/i })).toBeInTheDocument()
  })

  it('renders avatar with user initial', () => {
    renderWithProviders(<ProfilePage />, {
      preloadedState: defaultState,
    })

    const initial = mockUser.firstName.charAt(0).toUpperCase()
    expect(screen.getByText(initial, { selector: '[aria-hidden="true"]' })).toBeInTheDocument()
  })
})
