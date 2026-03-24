import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { renderHook, act } from '@testing-library/react'

const validateQueryMock = vi.fn()

vi.mock('@/lib/api/services/alert.service', () => ({
  alertService: {
    validateQuery: validateQueryMock,
  },
}))

describe('useQueryValidation', () => {
  beforeEach(() => {
    validateQueryMock.mockReset()
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('returns valid=true immediately for empty/whitespace queries', async () => {
    const { useQueryValidation } = await import('@/pages/alerts/hooks/useQueryValidation')

    const { result } = renderHook(() => useQueryValidation('   '))

    expect(result.current).toEqual({
      valid: true,
      error: null,
      isValidating: false,
    })
    expect(validateQueryMock).not.toHaveBeenCalled()
  })

  it('validates the query asynchronously (valid=true)', async () => {
    const { useQueryValidation } = await import('@/pages/alerts/hooks/useQueryValidation')

    validateQueryMock.mockResolvedValue({ valid: true, error: null })

    const { result } = renderHook(() => useQueryValidation('level:ERROR'))

    // Let the hook's 400ms delay resolve.
    await act(async () => {
      vi.advanceTimersByTime(400)
    })
    // Flush promise microtasks from alertService.validateQuery().
    await Promise.resolve()

    expect(validateQueryMock).toHaveBeenCalledWith('level:ERROR')
    expect(result.current.valid).toBe(true)
    expect(result.current.error).toBeNull()
    expect(result.current.isValidating).toBe(false)
  })

  it('treats validateQuery errors as valid (fallback to valid=true)', async () => {
    const { useQueryValidation } = await import('@/pages/alerts/hooks/useQueryValidation')

    validateQueryMock.mockRejectedValue(new Error('Network error'))

    const { result } = renderHook(() => useQueryValidation('level:ERROR AND host:prod-*'))

    await act(async () => {
      vi.advanceTimersByTime(400)
    })
    await Promise.resolve()

    expect(validateQueryMock).toHaveBeenCalled()
    expect(result.current.valid).toBe(true)
    expect(result.current.error).toBeNull()
    expect(result.current.isValidating).toBe(false)
  })
})

