import { describe, it, expect } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import { renderWithProviders } from '../test-utils'
import { DashboardPage } from '@/pages/DashboardPage'
import { mockUser, mockTenants, mockMembers } from '../mocks/handlers'
import { server } from '../mocks/server'
import { http, HttpResponse } from 'msw'

describe('DashboardPage', () => {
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

  it('renders welcome message with user first name', () => {
    renderWithProviders(<DashboardPage />, {
      preloadedState: defaultState,
    })

    expect(screen.getByRole('heading', { name: new RegExp(`Welcome.*${mockUser.firstName}`) })).toBeInTheDocument()
  })

  it('displays current organization name in description', () => {
    renderWithProviders(<DashboardPage />, {
      preloadedState: defaultState,
    })

    expect(screen.getByText('Tenant One')).toBeInTheDocument()
  })

  it('shows member count stat card after loading', async () => {
    renderWithProviders(<DashboardPage />, {
      preloadedState: defaultState,
    })

    await waitFor(() => {
      expect(screen.getByText(String(mockMembers.length))).toBeInTheDocument()
    })
  })

  it('displays stat cards for members, invitations, domains, status', async () => {
    renderWithProviders(<DashboardPage />, {
      preloadedState: defaultState,
    })

    expect(screen.getByText('Members')).toBeInTheDocument()
    expect(screen.getByText('Pending Invitations')).toBeInTheDocument()
    expect(screen.getByText('Domains')).toBeInTheDocument()
    expect(screen.getByText('Status')).toBeInTheDocument()
  })

  it('shows getting started section', () => {
    renderWithProviders(<DashboardPage />, {
      preloadedState: defaultState,
    })

    expect(screen.getByText('Getting Started')).toBeInTheDocument()
    expect(screen.getByText('Create an organization')).toBeInTheDocument()
    expect(screen.getByText('Invite team members')).toBeInTheDocument()
  })

  it('handles member loading failure silently', async () => {
    server.use(
      http.get('/api/users', () => {
        return new HttpResponse(null, { status: 500 })
      })
    )

    renderWithProviders(<DashboardPage />, {
      preloadedState: defaultState,
    })

    await waitFor(() => {
      expect(screen.getByText('Members')).toBeInTheDocument()
    })
  })
})
