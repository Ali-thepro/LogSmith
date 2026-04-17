import { describe, it, expect, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import { renderWithProviders } from '../test-utils'
import { DashboardPage } from '@/pages/DashboardPage'
import { mockUser, mockTenants, mockMembers } from '../mocks/handlers'
import { server } from '../mocks/server'
import { http, HttpResponse } from 'msw'

vi.mock('@/components/charts/TimeSeriesBarChart', () => ({
  TimeSeriesBarChart: () => <div data-testid="time-series-bar-chart" />,
}))

vi.mock('@/hooks/dashboard/useDashboardVolume', () => ({
  useDashboardVolume: () => ({
    data: { services: [] },
    loading: false,
    error: null,
  }),
}))

vi.mock('@/hooks/dashboard/useServicesSummary', () => ({
  useServicesSummary: () => ({
    data: { services: [] },
    loading: false,
    error: null,
  }),
}))

vi.mock('@/hooks/dashboard/useRecentAlerts', () => ({
  useRecentAlerts: () => ({
    data: [],
    loading: false,
    error: null,
  }),
}))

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
