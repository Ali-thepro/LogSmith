import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { render, screen, act } from '@testing-library/react'

const validateQueryMock = vi.fn()

vi.mock('@/lib/api/services/alert.service', () => ({
  alertService: {
    validateQuery: validateQueryMock,
  },
}))

describe('QueryEditor', () => {
  beforeEach(() => {
    validateQueryMock.mockReset()
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('shows validation error text and destructive border when query is invalid', async () => {
    validateQueryMock.mockResolvedValueOnce({
      valid: false,
      error: 'Bad query',
    })

    const { QueryEditor } = await import('@/pages/alerts/components/QueryEditor')

    const onChange = vi.fn()
    render(
      <QueryEditor
        value="level:ERROR"
        onChange={onChange}
        fields={['field1', 'field2']}
        isLoadingFields={false}
        noProfile={false}
        noService={false}
      />
    )

    const textarea = screen.getByPlaceholderText('level:ERROR AND service_name:payment-api')

    await act(async () => {
      vi.advanceTimersByTime(400)
    })
    await Promise.resolve()

    expect(screen.getByText('Bad query')).toBeInTheDocument()
    expect(textarea).toHaveClass('border-destructive')
    expect(validateQueryMock).toHaveBeenCalledWith('level:ERROR')
  })
})

