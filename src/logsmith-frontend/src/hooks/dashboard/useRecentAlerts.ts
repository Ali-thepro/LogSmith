import { useEffect, useState } from 'react'
import { dashboardService, type RecentAlertFire } from '@/lib/api/services/dashboard.service'

export function useRecentAlerts(limit: number = 5) {
  const [data, setData] = useState<RecentAlertFire[]>([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    setLoading(true)
    setError(null)
    const controller = new AbortController()
    dashboardService
      .getRecentFires(limit, controller.signal)
      .then((res) => {
        if (controller.signal.aborted) return
        setData(res)
        setLoading(false)
      })
      .catch((err) => {
        if (controller.signal.aborted) return
        setError(err instanceof Error ? err.message : 'Failed to load alerts')
        setLoading(false)
      })
    return () => controller.abort()
  }, [limit])

  return { data, loading, error }
}
