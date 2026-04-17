import { useEffect, useState } from 'react'
import { dashboardService, type ServicesSummaryResponse } from '@/lib/api/services/dashboard.service'

export function useServicesSummary() {
  const [state, setState] = useState<{
    data: ServicesSummaryResponse | null
    error: string | null
    settled: boolean
  }>({
    data: null,
    error: null,
    settled: false,
  })

  useEffect(() => {
    const controller = new AbortController()
    dashboardService
      .getServicesSummary(controller.signal)
      .then((res) => {
        if (controller.signal.aborted) return
        setState({ data: res, error: null, settled: true })
      })
      .catch((err) => {
        if (controller.signal.aborted) return
        setState({
          data: null,
          error: err instanceof Error ? err.message : 'Failed to load summary',
          settled: true,
        })
      })
    return () => controller.abort()
  }, [])

  const data = state.data
  const loading = !state.settled
  const error = state.settled ? state.error : null

  return { data, loading, error }
}
