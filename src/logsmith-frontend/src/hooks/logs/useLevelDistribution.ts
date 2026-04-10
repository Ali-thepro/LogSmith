import { useState, useEffect } from 'react'
import { searchService } from '@/lib/api/services/search.service'
import type { AggregationRequest } from '@/types'

export interface UseLevelDistributionReturn {
  levels: Record<string, number>
  totalCount: number
  loading: boolean
  error: string | null
}

export function useLevelDistribution(
  aggregationRequest: AggregationRequest
): UseLevelDistributionReturn {
  const [levels, setLevels] = useState<Record<string, number>>({})
  const [totalCount, setTotalCount] = useState(0)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const requestKey = JSON.stringify(aggregationRequest)

  useEffect(() => {
    if (!aggregationRequest.serviceId) return

    setLoading(true)
    setError(null)

    const controller = new AbortController()

    searchService.getLevelDistribution(aggregationRequest, controller.signal)
      .then((res) => {
        if (controller.signal.aborted) return
        setLevels(res.levels)
        setTotalCount(res.totalCount)
        setLoading(false)
      })
      .catch((err) => {
        if (controller.signal.aborted) return
        setError(err instanceof Error ? err.message : 'Level distribution failed')
        setLoading(false)
      })

    return () => controller.abort()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [requestKey])

  return { levels, totalCount, loading, error }
}
