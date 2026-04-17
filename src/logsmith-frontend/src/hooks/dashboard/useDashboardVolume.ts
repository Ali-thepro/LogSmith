import { useEffect, useState } from 'react'
import { dashboardService, type DashboardVolumeResponse } from '@/lib/api/services/dashboard.service'

export function useDashboardVolume(interval: string = '1h') {
  const [state, setState] = useState<{
    data: DashboardVolumeResponse | null
    error: string | null
    settledInterval: string | null
  }>({
    data: null,
    error: null,
    settledInterval: null,
  })

  useEffect(() => {
    const controller = new AbortController()
    const currentInterval = interval
    dashboardService
      .getVolume(currentInterval, controller.signal)
      .then((res) => {
        if (controller.signal.aborted) return
        setState({ data: res, error: null, settledInterval: currentInterval })
      })
      .catch((err) => {
        if (controller.signal.aborted) return
        setState({
          data: null,
          error: err instanceof Error ? err.message : 'Failed to load volume',
          settledInterval: currentInterval,
        })
      })
    return () => controller.abort()
  }, [interval])

  const data = state.settledInterval === interval ? state.data : null
  const loading = state.settledInterval !== interval
  const error = state.settledInterval === interval ? state.error : null

  return { data, loading, error }
}
