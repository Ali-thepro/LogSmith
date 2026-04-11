import { useState, useEffect, useCallback, useRef } from 'react'
import { searchService } from '@/lib/api/services/search.service'
import type { LogEntry, LogSearchRequest } from '@/types'

export interface UseLogSearchReturn {
  logs: LogEntry[]
  totalHits: number
  hasMore: boolean
  tookMs: number
  loading: boolean
  loadingMore: boolean
  error: string | null
  loadMore: () => void
  reset: () => void
}

export function useLogSearch(
  searchRequest: Omit<LogSearchRequest, 'searchAfter' | 'size'>
): UseLogSearchReturn {
  const [logs, setLogs] = useState<LogEntry[]>([])
  const [totalHits, setTotalHits] = useState(0)
  const [hasMore, setHasMore] = useState(false)
  const [tookMs, setTookMs] = useState(0)
  const [loading, setLoading] = useState(false)
  const [loadingMore, setLoadingMore] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const searchAfterRef = useRef<unknown[] | undefined>(undefined)

  const requestKey = JSON.stringify(searchRequest)

  useEffect(() => {
    if (!searchRequest.serviceId) return

    searchAfterRef.current = undefined
    setLoading(true)
    setError(null)

    const controller = new AbortController()

    searchService.searchLogs(
      { ...searchRequest, size: 100 },
      controller.signal
    )
      .then((res) => {
        if (controller.signal.aborted) return
        setLogs(res.hits)
        setTotalHits(res.totalHits)
        setHasMore(res.hasMore)
        setTookMs(res.tookMs)
        searchAfterRef.current = res.searchAfter
        setLoading(false)
      })
      .catch((err) => {
        if (controller.signal.aborted) return
        setError(err instanceof Error ? err.message : 'Search failed')
        setLogs([])
        setTotalHits(0)
        setHasMore(false)
        setLoading(false)
      })

    return () => controller.abort()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [requestKey])

  const searchRequestRef = useRef(searchRequest)
  const hasMoreRef = useRef(hasMore)
  const loadingMoreRef = useRef(loadingMore)
  useEffect(() => { searchRequestRef.current = searchRequest }, [searchRequest])
  useEffect(() => { hasMoreRef.current = hasMore }, [hasMore])
  useEffect(() => { loadingMoreRef.current = loadingMore }, [loadingMore])

  const loadMore = useCallback(() => {
    if (!searchRequestRef.current.serviceId || !hasMoreRef.current || loadingMoreRef.current || !searchAfterRef.current) return

    setLoadingMore(true)
    const controller = new AbortController()

    searchService.searchLogs(
      { ...searchRequestRef.current, searchAfter: searchAfterRef.current, size: 100 },
      controller.signal
    )
      .then((res) => {
        if (controller.signal.aborted) return
        setLogs((prev) => [...prev, ...res.hits])
        setTotalHits(res.totalHits)
        setHasMore(res.hasMore)
        setTookMs(res.tookMs)
        searchAfterRef.current = res.searchAfter
        setLoadingMore(false)
      })
      .catch((err) => {
        if (controller.signal.aborted) return
        setError(err instanceof Error ? err.message : 'Failed to load more')
        setLoadingMore(false)
      })
  }, [])

  const reset = useCallback(() => {
    setLogs([])
    setTotalHits(0)
    setHasMore(false)
    setTookMs(0)
    setError(null)
    searchAfterRef.current = undefined
  }, [])

  return { logs, totalHits, hasMore, tookMs, loading, loadingMore, error, loadMore, reset }
}
