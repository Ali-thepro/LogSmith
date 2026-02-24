import { describe, it, expect } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import { renderWithProviders } from '../../test-utils'
import { TeamPage } from '@/pages/settings/TeamPage'
import { mockTenants, mockMembers, mockInvitations } from '../../mocks/handlers'

describe('TeamPage', () => {
  const defaultState = {
    user: {
      data: null,
      status: 'idle' as const,
      error: null,
    },
    tenant: {
      tenants: mockTenants,
      currentTenant: mockTenants[0],
      status: 'succeeded' as const,
      error: null,
    },
  }

  it('renders the team management heading', () => {
    renderWithProviders(<TeamPage />, {
      preloadedState: defaultState,
    })

    expect(screen.getByText('Team Management')).toBeInTheDocument()
  })

  it('displays members table after loading', async () => {
    renderWithProviders(<TeamPage />, {
      preloadedState: defaultState,
    })

    await waitFor(() => {
      expect(screen.getByText(mockMembers[0].displayName)).toBeInTheDocument()
      expect(screen.getByText(mockMembers[1].displayName)).toBeInTheDocument()
    })
  })

  it('displays member emails', async () => {
    renderWithProviders(<TeamPage />, {
      preloadedState: defaultState,
    })

    await waitFor(() => {
      expect(screen.getByText(mockMembers[0].email)).toBeInTheDocument()
      expect(screen.getByText(mockMembers[1].email)).toBeInTheDocument()
    })
  })

  it('displays pending invitations', async () => {
    renderWithProviders(<TeamPage />, {
      preloadedState: defaultState,
    })

    await waitFor(() => {
      expect(screen.getByText(mockInvitations[0].email)).toBeInTheDocument()
      expect(screen.getByText('PENDING')).toBeInTheDocument()
    })
  })

  it('renders invite form with email field', () => {
    renderWithProviders(<TeamPage />, {
      preloadedState: defaultState,
    })

    expect(screen.getByLabelText(/email address/i)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /send invite/i })).toBeInTheDocument()
  })

  it('renders remove buttons for members', async () => {
    renderWithProviders(<TeamPage />, {
      preloadedState: defaultState,
    })

    await waitFor(() => {
      const removeButtons = screen.getAllByRole('button', { name: /remove/i })
      expect(removeButtons.length).toBe(mockMembers.length)
    })
  })

  it('renders action buttons for invitations', async () => {
    renderWithProviders(<TeamPage />, {
      preloadedState: defaultState,
    })

    await waitFor(() => {
      expect(screen.getByRole('button', { name: /resend/i })).toBeInTheDocument()
      expect(screen.getByRole('button', { name: /cancel/i })).toBeInTheDocument()
    })
  })

  it('shows member count in description', async () => {
    renderWithProviders(<TeamPage />, {
      preloadedState: defaultState,
    })

    await waitFor(() => {
      expect(screen.getByText(`${mockMembers.length} members in this organization`)).toBeInTheDocument()
    })
  })
})
