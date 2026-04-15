import { useEffect, useState } from 'react'
import { dashboardService, type ServicesSummaryResponse } from '@/lib/api/services/dashboard.service'

export function useServicesSummary() {
  const [data, setData] = useState<ServicesSummaryResponse | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    setLoading(true)
    setError(null)
    const controller = new AbortController()
    dashboardService
      .getServicesSummary(controller.signal)
      .then((res) => {
        if (controller.signal.aborted) return
        setData(res)
        setLoading(false)
      })
      .catch((err) => {
        if (controller.signal.aborted) return
        setError(err instanceof Error ? err.message : 'Failed to load summary')
        setLoading(false)
      })
    return () => controller.abort()
  }, [])

  return { data, loading, error }
}
