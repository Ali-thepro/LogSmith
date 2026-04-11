import { useState, useEffect, useCallback, useRef } from 'react'
import { searchService } from '@/lib/api/services/search.service'
import type { FieldInfo } from '@/types'

const PRIORITY_FIELDS = ['@timestamp', 'level', 'message', 'raw']

function sortFields(fields: FieldInfo[]): FieldInfo[] {
  return [...fields].sort((a, b) => {
    const aIdx = PRIORITY_FIELDS.indexOf(a.name)
    const bIdx = PRIORITY_FIELDS.indexOf(b.name)
    if (aIdx >= 0 && bIdx >= 0) return aIdx - bIdx
    if (aIdx >= 0) return -1
    if (bIdx >= 0) return 1
    return a.name.localeCompare(b.name)
  })
}

export interface UseFieldDiscoveryReturn {
  fields: FieldInfo[]
  loading: boolean
  error: string | null
  refresh: () => void
}

export function useFieldDiscovery(serviceId: string | undefined): UseFieldDiscoveryReturn {
  const [fields, setFields] = useState<FieldInfo[]>([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const cache = useRef<Map<string, FieldInfo[]>>(new Map())

  useEffect(() => {
    if (!serviceId) {
      /* eslint-disable react-hooks/set-state-in-effect -- clear fields when no service */
      setFields([])
      /* eslint-enable react-hooks/set-state-in-effect */
      return
    }

    const cached = cache.current.get(serviceId)
    if (cached) {
      setFields(cached)
      return
    }

    setLoading(true)
    setError(null)

    const controller = new AbortController()

    searchService.getFields(serviceId, controller.signal)
      .then((result) => {
        if (controller.signal.aborted) return
        const sorted = sortFields(result)
        cache.current.set(serviceId, sorted)
        setFields(sorted)
        setLoading(false)
      })
      .catch((err) => {
        if (controller.signal.aborted) return
        setError(err instanceof Error ? err.message : 'Failed to load fields')
        setLoading(false)
      })

    return () => controller.abort()
  }, [serviceId])

  const refresh = useCallback(() => {
    if (serviceId) {
      cache.current.delete(serviceId)
      setLoading(true)
      searchService.getFields(serviceId)
        .then((result) => {
          const sorted = sortFields(result)
          cache.current.set(serviceId, sorted)
          setFields(sorted)
          setLoading(false)
        })
        .catch(() => setLoading(false))
    }
  }, [serviceId])

  return { fields, loading, error, refresh }
}
