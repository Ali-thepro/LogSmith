import { describe, it, expect, vi } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'

const getHistoryMock = vi.fn()

vi.mock('@/lib/api/services/alert.service', () => ({
  alertService: {
    getHistory: getHistoryMock,
  },
}))

const toastErrorMock = vi.fn()
vi.mock('sonner', () => ({
  toast: {
    error: toastErrorMock,
  },
}))

describe('AlertHistoryTable', () => {
  it('shows empty state when history is empty', async () => {
    getHistoryMock.mockResolvedValueOnce({
      empty: true,
      content: [],
      number: 0,
      totalPages: 1,
    })

    const { AlertHistoryTable } = await import('@/pages/alerts/components/AlertHistoryTable')
    render(<AlertHistoryTable ruleId="rule-1" />)

    expect(screen.queryByText('No alerts have fired yet')).not.toBeInTheDocument()

    await waitFor(() => {
      expect(screen.getByText('No alerts have fired yet')).toBeInTheDocument()
    })
    expect(toastErrorMock).not.toHaveBeenCalled()
  })

  it('renders a single history row when history has content', async () => {
    getHistoryMock.mockResolvedValueOnce({
      empty: false,
      content: [
        {
          id: 'fire-1',
          firedAt: '2026-03-01T00:00:00.000Z',
          evaluatedCount: 5,
          windowSeconds: 60,
          notificationStatus: 'SUCCESS',
          errorMessage: 'Something went wrong',
        },
      ],
      number: 0,
      totalPages: 3,
      size: 10,
      totalElements: 1,
    })

    const { AlertHistoryTable } = await import('@/pages/alerts/components/AlertHistoryTable')
    render(<AlertHistoryTable ruleId="rule-1" />)

    // Wait for async fetch.
    await waitFor(() => {
      expect(screen.getByText('SUCCESS')).toBeInTheDocument()
    })

    expect(screen.getByText('5')).toBeInTheDocument()
    expect(screen.getByText('1 minute')).toBeInTheDocument()
    expect(screen.getByText('Something went wrong')).toBeInTheDocument()
    expect(screen.getByText('Page 1 of 3')).toBeInTheDocument()
  })

  it('shows toast error when getHistory throws', async () => {
    getHistoryMock.mockRejectedValueOnce(new Error('Network error'))

    const { AlertHistoryTable } = await import('@/pages/alerts/components/AlertHistoryTable')
    render(<AlertHistoryTable ruleId="rule-1" />)

    await waitFor(() => {
      expect(toastErrorMock).toHaveBeenCalledWith('Failed to load fire history')
    })
  })
})

