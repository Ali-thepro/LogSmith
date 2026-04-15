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
  interval: string,
  hasLevelField: boolean = true
): UseHistogramReturn {
  const [data, setData] = useState<LevelHistogramResponse | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const requestKey = JSON.stringify({ ...aggregationRequest, interval, hasLevelField })

  useEffect(() => {
    if (!aggregationRequest.serviceId) return

    setLoading(true)
    setError(null)

    const controller = new AbortController()

    const toUnifiedHistogram = (res: { buckets: { timestamp: string; count: number }[]; totalCount: number }): LevelHistogramResponse => ({
      buckets: res.buckets.map((b) => ({
        timestamp: b.timestamp,
        level: 'ALL',
        count: b.count,
      })),
      totalCount: res.totalCount,
    })

    const fetchPromise = hasLevelField
      ? searchService
          .getLevelHistogram(aggregationRequest, interval, controller.signal)
          .then(async (res): Promise<LevelHistogramResponse> => {
            // Mapping can declare "level" even when documents do not have level values.
            // In that case level-histogram returns zero while plain histogram has data.
            if (res.totalCount > 0) {
              return res
            }
            const plain = await searchService.getHistogram(aggregationRequest, interval, controller.signal)
            return toUnifiedHistogram(plain)
          })
      : searchService
          .getHistogram(aggregationRequest, interval, controller.signal)
          .then((res): LevelHistogramResponse => toUnifiedHistogram(res))

    fetchPromise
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
