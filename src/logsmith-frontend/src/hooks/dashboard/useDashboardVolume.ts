import { useEffect, useState } from 'react'
import { dashboardService, type DashboardVolumeResponse } from '@/lib/api/services/dashboard.service'

export function useDashboardVolume(interval: string = '1h') {
  const [data, setData] = useState<DashboardVolumeResponse | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    setLoading(true)
    setError(null)
    const controller = new AbortController()
    dashboardService
      .getVolume(interval, controller.signal)
      .then((res) => {
        if (controller.signal.aborted) return
        setData(res)
        setLoading(false)
      })
      .catch((err) => {
        if (controller.signal.aborted) return
        setError(err instanceof Error ? err.message : 'Failed to load volume')
        setLoading(false)
      })
    return () => controller.abort()
  }, [interval])

  return { data, loading, error }
}
