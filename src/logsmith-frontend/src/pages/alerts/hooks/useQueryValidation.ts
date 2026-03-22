import { useState, useEffect } from 'react'
import { alertService } from '@/lib/api/services/alert.service'

interface ValidationState {
  valid: boolean
  error: string | null
  isValidating: boolean
}

export function useQueryValidation(query: string): ValidationState {
  const trimmed = query.trim()

  const [asyncResult, setAsyncResult] = useState<{
    valid: boolean
    error: string | null
  } | null>(null)
  const [isValidating, setIsValidating] = useState(false)

  useEffect(() => {
    /* eslint-disable react-hooks/set-state-in-effect */
    if (!trimmed) {
      setAsyncResult(null)
      setIsValidating(false)
      /* eslint-enable react-hooks/set-state-in-effect */
      return
    }

    let cancelled = false
    const run = async () => {
      setIsValidating(true)
      setAsyncResult(null)
      try {
        await new Promise<void>(resolve => {
          setTimeout(resolve, 400)
        })
        if (cancelled) return
        const result = await alertService.validateQuery(query)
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
    /* eslint-enable react-hooks/set-state-in-effect */
    return () => {
      cancelled = true
    }
  }, [query, trimmed])

  if (!trimmed) {
    return { valid: true, error: null, isValidating: false }
  }

  return {
    valid: asyncResult?.valid ?? true,
    error: asyncResult?.error ?? null,
    isValidating,
  }
}
