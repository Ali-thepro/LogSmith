import { useEffect, useState } from 'react'
import { dashboardService, type RecentAlertFire } from '@/lib/api/services/dashboard.service'

export function useRecentAlerts(limit: number = 5) {
  const [state, setState] = useState<{
    data: RecentAlertFire[]
    error: string | null
    settledLimit: number | null
  }>({
    data: [],
    error: null,
    settledLimit: null,
  })

  useEffect(() => {
    const controller = new AbortController()
    const currentLimit = limit
    dashboardService
      .getRecentFires(currentLimit, controller.signal)
      .then((res) => {
        if (controller.signal.aborted) return
        setState({ data: res, error: null, settledLimit: currentLimit })
      })
      .catch((err) => {
        if (controller.signal.aborted) return
        setState({
          data: [],
          error: err instanceof Error ? err.message : 'Failed to load alerts',
          settledLimit: currentLimit,
        })
      })
    return () => controller.abort()
  }, [limit])

  const data = state.settledLimit === limit ? state.data : []
  const loading = state.settledLimit !== limit
  const error = state.settledLimit === limit ? state.error : null

  return { data, loading, error }
}
