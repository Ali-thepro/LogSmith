import { useState, useEffect, useRef, useCallback } from 'react'

export type AutoRefreshInterval = 'off' | '5s' | '10s' | '30s' | '1m' | '5m'

const INTERVAL_MS: Record<AutoRefreshInterval, number> = {
  'off': 0,
  '5s': 5_000,
  '10s': 10_000,
  '30s': 30_000,
  '1m': 60_000,
  '5m': 300_000,
}

export interface UseAutoRefreshReturn {
  interval: AutoRefreshInterval
  setInterval: (interval: AutoRefreshInterval) => void
  isPaused: boolean
}

export function useAutoRefresh(onRefresh: () => void): UseAutoRefreshReturn {
  const [interval, setIntervalState] = useState<AutoRefreshInterval>(() => {
    try {
      const stored = localStorage.getItem('logsmith:auto-refresh')
      return (stored as AutoRefreshInterval) ?? 'off'
    } catch {
      return 'off'
    }
  })

  const lastInteractionRef = useRef(0)
  const [isPaused, setIsPaused] = useState(false)
  const onRefreshRef = useRef(onRefresh)

  // Update ref in effect, not during render
  useEffect(() => {
    onRefreshRef.current = onRefresh
  }, [onRefresh])

  const setInterval = useCallback((val: AutoRefreshInterval) => {
    setIntervalState(val)
    localStorage.setItem('logsmith:auto-refresh', val)
  }, [])

  // Track user interaction to pause auto-refresh
  useEffect(() => {
    lastInteractionRef.current = Date.now()
    const handler = () => {
      lastInteractionRef.current = Date.now()
      setIsPaused(true)
    }
    const events = ['scroll', 'keydown', 'mousedown'] as const
    for (const evt of events) {
      window.addEventListener(evt, handler, { passive: true })
    }
    return () => {
      for (const evt of events) {
        window.removeEventListener(evt, handler)
      }
    }
  }, [])

  // Resume after 3s of inactivity
  useEffect(() => {
    if (!isPaused) return
    const timer = window.setInterval(() => {
      if (Date.now() - lastInteractionRef.current > 3_000) {
        setIsPaused(false)
      }
    }, 1_000)
    return () => window.clearInterval(timer)
  }, [isPaused])

  // Run auto-refresh
  useEffect(() => {
    const ms = INTERVAL_MS[interval]
    if (ms === 0) return

    const timer = window.setInterval(() => {
      if (!isPaused) {
        onRefreshRef.current()
      }
    }, ms)

    return () => window.clearInterval(timer)
  }, [interval, isPaused])

  return { interval, setInterval, isPaused }
}
