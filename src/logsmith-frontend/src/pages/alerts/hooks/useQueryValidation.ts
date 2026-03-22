import { useState, useEffect } from 'react'
import { alertService } from '@/lib/api/services/alert.service'

interface ValidationState {
  valid: boolean
  error: string | null
  isValidating: boolean
}

export function useQueryValidation(query: string): ValidationState {
  const [state, setState] = useState<ValidationState>({
    valid: true,
    error: null,
    isValidating: false,
  })

  useEffect(() => {
    if (!query.trim()) {
      const id = requestAnimationFrame(() => {
        setState({ valid: true, error: null, isValidating: false })
      })
      return () => cancelAnimationFrame(id)
    }

    const id = requestAnimationFrame(() => {
      setState(prev => ({ ...prev, isValidating: true }))
    })

    const timer = setTimeout(async () => {
      try {
        const result = await alertService.validateQuery(query)
        setState({ valid: result.valid, error: result.error, isValidating: false })
      } catch {
        setState({ valid: true, error: null, isValidating: false })
      }
    }, 400)

    return () => {
      cancelAnimationFrame(id)
      clearTimeout(timer)
    }
  }, [query])

  return state
}
