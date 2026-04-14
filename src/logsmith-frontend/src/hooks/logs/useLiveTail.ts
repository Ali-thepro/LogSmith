import { useCallback, useEffect, useRef, useState } from 'react'
import {
  openLiveTail,
  postLiveTailQuery,
  type LiveTailConnection,
} from '@/lib/api/services/live-tail.service'
import type { LogEntry } from '@/types'
import type {
  LiveStatus,
  LiveTailEvent,
  LiveTailRequest,
} from '@/types/live-tail.types'

const BUFFER_CAP = 1000
const IDLE_TIMEOUT_MS = 10 * 60 * 1000

export interface UseLiveTailOptions {
  enabled: boolean
  request: LiveTailRequest
  expanded: boolean
  onFiltersSyncedRef?: React.MutableRefObject<boolean>
}

export interface UseLiveTailReturn {
  logs: LogEntry[]
  status: LiveStatus
  streamId: string | null
  error: string | null
  pendingCount: number
  frozen: boolean
  paused: boolean
  scrolled: boolean
  hidden: boolean
  emittedPerSecond: number
  totalReceived: number
  pause: () => void
  resume: () => void
  togglePause: () => void
  clear: () => void
  setScrolled: (v: boolean) => void
  reconnect: () => void
  noteInteraction: () => void
}

export function useLiveTail(options: UseLiveTailOptions): UseLiveTailReturn {
  const { enabled, request, expanded } = options

  const [logs, setLogs] = useState<LogEntry[]>([])
  const [status, setStatus] = useState<LiveStatus>('idle')
  const [streamId, setStreamId] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [pendingCount, setPendingCount] = useState(0)
  const [paused, setPaused] = useState(false)
  const [scrolled, setScrolledState] = useState(false)
  const [hidden, setHidden] = useState(
    typeof document !== 'undefined' && document.visibilityState === 'hidden',
  )
  const [emittedPerSecond, setEmittedPerSecond] = useState(0)
  const [totalReceived, setTotalReceived] = useState(0)

  const connectionRef = useRef<LiveTailConnection | null>(null)
  const streamIdRef = useRef<string | null>(null)
  const reconnectRef = useRef<() => void>(() => {})
  const pendingRef = useRef<LogEntry[]>([])
  const flushScheduledRef = useRef(false)
  const rafHandleRef = useRef<number | null>(null)
  const lastInteractionRef = useRef<number>(Date.now())
  const idleTimerRef = useRef<ReturnType<typeof setInterval> | null>(null)
  const emittedTickRef = useRef({ count: 0, lastAt: Date.now() })

  // --- Synchronous freeze refs (updated immediately, no React roundtrip) ---
  const frozenRef = useRef(false)
  const pausedRef = useRef(false)
  const scrolledRef = useRef(false)
  const expandedRef = useRef(false)
  const hiddenRef = useRef(
    typeof document !== 'undefined' && document.visibilityState === 'hidden',
  )

  const syncFrozen = useCallback(() => {
    frozenRef.current =
      pausedRef.current || scrolledRef.current || expandedRef.current || hiddenRef.current
  }, [])

  const flushPending = useCallback(() => {
    flushScheduledRef.current = false
    rafHandleRef.current = null
    if (frozenRef.current) {
      if (pendingRef.current.length > 0) setPendingCount(pendingRef.current.length)
      return
    }
    const batch = pendingRef.current
    if (batch.length === 0) return
    pendingRef.current = []
    setPendingCount(0)
    setLogs((prev) => {
      const next = [...batch.slice().reverse(), ...prev]
      return next.length > BUFFER_CAP ? next.slice(0, BUFFER_CAP) : next
    })
  }, [])

  const scheduleFlush = useCallback(() => {
    if (flushScheduledRef.current) return
    flushScheduledRef.current = true
    if (typeof requestAnimationFrame === 'function') {
      rafHandleRef.current = requestAnimationFrame(() => flushPending())
    } else {
      setTimeout(flushPending, 16)
    }
  }, [flushPending])

  // --- Sync expanded prop into ref ---
  useEffect(() => {
    expandedRef.current = expanded
    syncFrozen()
    if (!frozenRef.current) flushPending()
  }, [expanded, syncFrozen, flushPending])

  // --- Public setScrolled: updates ref + state synchronously ---
  const setScrolled = useCallback(
    (v: boolean) => {
      scrolledRef.current = v
      syncFrozen()
      setScrolledState(v)
      if (!frozenRef.current) flushPending()
    },
    [syncFrozen, flushPending],
  )

  const handleEvent = useCallback(
    (event: LiveTailEvent) => {
      switch (event.type) {
        case 'ready':
          streamIdRef.current = event.data.streamId
          setStreamId(event.data.streamId)
          setStatus((s) => (s === 'connecting' ? 'streaming' : s))
          break
        case 'log': {
          setTotalReceived((n) => n + 1)
          emittedTickRef.current.count += 1
          pendingRef.current.push(event.data)
          if (frozenRef.current) {
            setPendingCount(pendingRef.current.length)
          } else {
            scheduleFlush()
          }
          break
        }
        case 'error':
          setError(event.data.message || event.data.reason)
          setStatus('error')
          break
        case 'auth-expiring':
          reconnectRef.current()
          break
        case 'idle-timeout':
          setStatus('timed-out')
          break
      }
    },
    [scheduleFlush],
  )

  const disconnect = useCallback(() => {
    connectionRef.current?.close()
    connectionRef.current = null
  }, [])

  const requestKey = JSON.stringify(request)
  const requestRef = useRef(request)
  useEffect(() => {
    requestRef.current = request
  }, [request])

  const connect = useCallback(() => {
    disconnect()
    if (!enabled || !request.serviceId) return
    setStatus('connecting')
    setError(null)
    setStreamId(null)
    streamIdRef.current = null

    connectionRef.current = openLiveTail(requestRef.current, {
      onOpen: () => {},
      onEvent: handleEvent,
      onError: (err) => {
        const msg = err instanceof Error ? err.message : String(err)
        setError(msg)
        setStatus('error')
      },
      onClose: () => {
        setStatus((s) => (s === 'error' || s === 'timed-out' ? s : 'idle'))
      },
    })
  }, [enabled, request.serviceId, handleEvent, disconnect])

  useEffect(() => {
    if (!enabled) {
      disconnect()
      setStatus('idle')
      return
    }
    connect()
    return () => disconnect()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [enabled, request.serviceId])

  // Sidechannel filter updates while a stream is open.
  const skipNextSidechannelRef = useRef(true)
  useEffect(() => {
    if (skipNextSidechannelRef.current) {
      skipNextSidechannelRef.current = false
      return
    }
    const id = streamIdRef.current
    if (!enabled || !id) return
    postLiveTailQuery(id, {
      query: requestRef.current.query,
      levels: requestRef.current.levels,
      fieldFilters: requestRef.current.fieldFilters,
    }).catch((err) => {
      console.error('live-tail sidechannel update failed', err)
    })
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [requestKey])

  // Page visibility - freeze rendering when hidden.
  useEffect(() => {
    if (typeof document === 'undefined') return
    const onVis = () => {
      const h = document.visibilityState === 'hidden'
      hiddenRef.current = h
      syncFrozen()
      setHidden(h)
      if (!frozenRef.current) flushPending()
    }
    document.addEventListener('visibilitychange', onVis)
    return () => document.removeEventListener('visibilitychange', onVis)
  }, [syncFrozen, flushPending])

  // Idle timer - 10 minutes without interaction disconnects.
  const noteInteraction = useCallback(() => {
    lastInteractionRef.current = Date.now()
  }, [])

  useEffect(() => {
    if (!enabled) return
    lastInteractionRef.current = Date.now()
    idleTimerRef.current = setInterval(() => {
      if (Date.now() - lastInteractionRef.current >= IDLE_TIMEOUT_MS) {
        disconnect()
        setStatus('timed-out')
      }
    }, 30_000)
    return () => {
      if (idleTimerRef.current) clearInterval(idleTimerRef.current)
      idleTimerRef.current = null
    }
  }, [enabled, disconnect])

  // Local emitted-per-second tick.
  useEffect(() => {
    if (!enabled) {
      setEmittedPerSecond(0)
      return
    }
    const id = setInterval(() => {
      const now = Date.now()
      const elapsed = Math.max(1, now - emittedTickRef.current.lastAt) / 1000
      const rate = emittedTickRef.current.count / elapsed
      setEmittedPerSecond(Math.round(rate))
      emittedTickRef.current = { count: 0, lastAt: now }
    }, 1_000)
    return () => clearInterval(id)
  }, [enabled])

  // Unmount cleanup.
  useEffect(() => {
    return () => {
      if (rafHandleRef.current !== null && typeof cancelAnimationFrame === 'function') {
        cancelAnimationFrame(rafHandleRef.current)
      }
      connectionRef.current?.close()
      connectionRef.current = null
    }
  }, [])

  const pause = useCallback(() => {
    pausedRef.current = true
    syncFrozen()
    setPaused(true)
  }, [syncFrozen])

  const resume = useCallback(() => {
    pausedRef.current = false
    syncFrozen()
    setPaused(false)
    if (!frozenRef.current) flushPending()
  }, [syncFrozen, flushPending])

  const togglePause = useCallback(() => {
    if (pausedRef.current) {
      resume()
    } else {
      pause()
    }
  }, [pause, resume])

  const clear = useCallback(() => {
    pendingRef.current = []
    setPendingCount(0)
    setLogs([])
    setTotalReceived(0)
  }, [])

  const reconnect = useCallback(() => {
    skipNextSidechannelRef.current = true
    connect()
  }, [connect])
  reconnectRef.current = reconnect

  const frozen = paused || scrolled || expanded || hidden

  return {
    logs,
    status,
    streamId,
    error,
    pendingCount,
    frozen,
    paused,
    scrolled,
    hidden,
    emittedPerSecond,
    totalReceived,
    pause,
    resume,
    togglePause,
    clear,
    setScrolled,
    reconnect,
    noteInteraction,
  }
}
