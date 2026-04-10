import { useState, useEffect } from 'react'
import { searchService } from '@/lib/api/services/search.service'
import type { AggregationRequest, LevelHistogramResponse } from '@/types'

export interface UseHistogramReturn {
  data: LevelHistogramResponse | null
  loading: boolean
  error: string | null
}

export function useHistogram(
  aggregationRequest: AggregationRequest,
  interval: string
): UseHistogramReturn {
  const [data, setData] = useState<LevelHistogramResponse | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const requestKey = JSON.stringify({ ...aggregationRequest, interval })

  useEffect(() => {
    if (!aggregationRequest.serviceId) return

    setLoading(true)
    setError(null)

    const controller = new AbortController()

    searchService.getLevelHistogram(aggregationRequest, interval, controller.signal)
      .then((res) => {
        if (controller.signal.aborted) return
        setData(res)
        setLoading(false)
      })
      .catch((err) => {
        if (controller.signal.aborted) return
        setError(err instanceof Error ? err.message : 'Histogram failed')
        setLoading(false)
      })

    return () => controller.abort()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [requestKey])

  return { data, loading, error }
}
