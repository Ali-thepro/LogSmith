import { useEffect, useState } from 'react'
import { alertService, type AlertFireStats } from '@/lib/api/services/alert.service'

export function useAlertFireStats(ruleId: string | undefined) {
  const [data, setData] = useState<AlertFireStats | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!ruleId) return
    setLoading(true)
    setError(null)
    const controller = new AbortController()
    alertService
      .getRuleFireStats(ruleId, controller.signal)
      .then((res) => {
        if (controller.signal.aborted) return
        setData(res)
        setLoading(false)
      })
      .catch((err) => {
        if (controller.signal.aborted) return
        setError(err instanceof Error ? err.message : 'Failed to load stats')
        setLoading(false)
      })
    return () => controller.abort()
  }, [ruleId])

  return { data, loading, error }
}
