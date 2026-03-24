import { useState, useEffect } from 'react'
import { alertService } from '@/lib/api/services/alert.service'
import { useDebounce } from '@/hooks/useDebounce'

interface ValidationState {
  valid: boolean
  error: string | null
  isValidating: boolean
}

export function useQueryValidation(query: string): ValidationState {
  const trimmed = query.trim()
  const debouncedQuery = useDebounce(query, 400)
  const debouncedTrimmed = debouncedQuery.trim()

  const [asyncResult, setAsyncResult] = useState<{
    valid: boolean
    error: string | null
  } | null>(null)
  const [isValidating, setIsValidating] = useState(false)

  useEffect(() => {
    if (!debouncedTrimmed) {
      setAsyncResult(null)
      setIsValidating(false)
      return
    }

    let cancelled = false
    const run = async () => {
      setIsValidating(true)
      setAsyncResult(null)
      try {
        const result = await alertService.validateQuery(debouncedQuery)
        if (!cancelled) {
          setAsyncResult({ valid: result.valid, error: result.error })
        }
      } catch {
        if (!cancelled) {
          setAsyncResult({ valid: true, error: null })
        }
      } finally {
        if (!cancelled) {
          setIsValidating(false)
        }
      }
    }

    void run()
    return () => {
      cancelled = true
    }
  }, [debouncedQuery, debouncedTrimmed])

  if (!trimmed) {
    return { valid: true, error: null, isValidating: false }
  }

  return {
    valid: asyncResult?.valid ?? true,
    error: asyncResult?.error ?? null,
    isValidating,
  }
}
