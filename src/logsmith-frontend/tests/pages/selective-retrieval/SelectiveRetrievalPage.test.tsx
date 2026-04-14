import { describe, expect, it } from 'vitest'
import userEvent from '@testing-library/user-event'
import { screen, waitFor } from '@testing-library/react'
import { renderWithProviders } from '../../test-utils'
import { SelectiveRetrievalPage } from '@/pages/selective-retrieval/SelectiveRetrievalPage'

describe('SelectiveRetrievalPage', () => {
  it('loads and displays retrieval jobs on mount', async () => {
    renderWithProviders(<SelectiveRetrievalPage />)

    await waitFor(() => {
      expect(screen.getByText(/7d95fe97/i)).toBeInTheDocument()
    })
    expect(screen.getByText(/total/i)).toBeInTheDocument()
  })

  it('creates a retrieval job and refreshes the list', async () => {
    const user = userEvent.setup()
    renderWithProviders(<SelectiveRetrievalPage />)

    await waitFor(() => {
      expect(screen.getByText('1 total')).toBeInTheDocument()
    })

    await user.click(screen.getByRole('button', { name: 'Retrieve Archive' }))
    await user.click(screen.getByRole('button', { name: 'Create' }))

    await waitFor(() => {
      expect(screen.getByText('2 total')).toBeInTheDocument()
    })
  })

  it('navigates to restore logs route for selected completed job', async () => {
    const user = userEvent.setup()
    renderWithProviders(<SelectiveRetrievalPage />)

    await waitFor(() => {
      expect(screen.getByText('COMPLETED')).toBeInTheDocument()
    })

    await user.click(screen.getByText('COMPLETED'))

    await waitFor(() => {
      expect(screen.getByRole('button', { name: /Open Restored Logs/i })).toBeEnabled()
    })

    await user.click(screen.getByRole('button', { name: /Open Restored Logs/i }))

    await waitFor(() => {
      expect(window.location.pathname).toBe('/logs/restore:7d95fe97-3f09-47ef-9cb4-fb5c9f23f58d')
      expect(window.location.search).toContain('preset=custom')
    })
  })
})
