import { describe, it, expect, vi } from 'vitest'
import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { renderWithProviders, defaultAuthContext } from '../test-utils'
import { Header } from '@/components/layout/Header'
import { SidebarProvider } from '@/components/ui/sidebar'
import { mockUser, mockTenants } from '../mocks/handlers'

describe('Header', () => {
  const defaultPreloadedState = {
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

  it('displays user display name', () => {
    renderWithProviders(
      <SidebarProvider>
        <Header />
      </SidebarProvider>,
      {
        preloadedState: defaultPreloadedState,
      }
    )

    expect(screen.getByText(mockUser.displayName)).toBeInTheDocument()
  })

  it('displays sign out button', () => {
    renderWithProviders(
      <SidebarProvider>
        <Header />
      </SidebarProvider>,
      {
        preloadedState: defaultPreloadedState,
      }
    )

    expect(screen.getByRole('button', { name: /sign out/i })).toBeInTheDocument()
  })

  it('calls logOut when sign out button is clicked', async () => {
    const user = userEvent.setup()
    const mockLogOut = vi.fn()

    renderWithProviders(
      <SidebarProvider>
        <Header />
      </SidebarProvider>,
      {
        preloadedState: defaultPreloadedState,
        authContext: {
          ...defaultAuthContext,
          logOut: mockLogOut,
        },
      }
    )

    const signOutButton = screen.getByRole('button', { name: /sign out/i })
    await user.click(signOutButton)

    expect(mockLogOut).toHaveBeenCalled()
  })

  it('renders theme toggle', () => {
    renderWithProviders(
      <SidebarProvider>
        <Header />
      </SidebarProvider>,
      {
        preloadedState: defaultPreloadedState,
      }
    )

    expect(screen.getByLabelText(/toggle theme/i)).toBeInTheDocument()
  })
})
