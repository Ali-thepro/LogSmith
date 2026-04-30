import { useCallback, useMemo, useState } from 'react'
import { useParams, useSearchParams } from 'react-router-dom'
import type {
  LogSearchParams, TimeRange, TimeRangePreset,
  FieldFilter, AggregationRequest, LogSearchRequest,
} from '@/types'

const PRESET_OFFSETS: Record<string, number> = {
  '1m': 60_000,
  '5m': 5 * 60_000,
  '15m': 15 * 60_000,
  '30m': 30 * 60_000,
  '1h': 3_600_000,
  '3h': 3 * 3_600_000,
  '6h': 6 * 3_600_000,
  '12h': 12 * 3_600_000,
  '24h': 24 * 3_600_000,
  '2d': 2 * 86_400_000,
  '7d': 7 * 86_400_000,
  '30d': 30 * 86_400_000,
}

function startOfDay(d: Date): Date {
  return new Date(d.getFullYear(), d.getMonth(), d.getDate())
}

function endOfDay(d: Date): Date {
  return new Date(d.getFullYear(), d.getMonth(), d.getDate(), 23, 59, 59, 999)
}

function startOfWeek(d: Date): Date {
  const day = d.getDay()
  const diff = day === 0 ? -6 : 1 - day // Monday-based week
  return startOfDay(new Date(d.getFullYear(), d.getMonth(), d.getDate() + diff))
}

function startOfMonth(d: Date): Date {
  return new Date(d.getFullYear(), d.getMonth(), 1)
}

function daysAgo(n: number): { from: string; to: string } {
  const now = new Date()
  const target = new Date(now.getFullYear(), now.getMonth(), now.getDate() - n)
  return { from: startOfDay(target).toISOString(), to: endOfDay(target).toISOString() }
}

function weeksAgo(n: number): { from: string; to: string } {
  const now = new Date()
  const weekStart = startOfWeek(now)
  const target = new Date(weekStart.getTime() - n * 7 * 86_400_000)
  const targetEnd = new Date(target.getTime() + 7 * 86_400_000 - 1)
  return { from: target.toISOString(), to: targetEnd.toISOString() }
}

function monthsAgo(n: number): { from: string; to: string } {
  const now = new Date()
  const from = new Date(now.getFullYear(), now.getMonth() - n, 1)
  const to = new Date(now.getFullYear(), now.getMonth() - n + 1, 0, 23, 59, 59, 999)
  return { from: from.toISOString(), to: to.toISOString() }
}

function computeTimeRange(preset: TimeRangePreset): { from: string; to: string } {
  const now = new Date()
  const nowMs = now.getTime()

  // Simple offset-based presets
  const offset = PRESET_OFFSETS[preset]
  if (offset) {
    return { from: new Date(nowMs - offset).toISOString(), to: now.toISOString() }
  }

  // Calendar-based presets
  switch (preset) {
    case 'yesterday': return daysAgo(1)
    case 'day-before': return daysAgo(2)
    case '3d-ago': return daysAgo(3)
    case '4d-ago': return daysAgo(4)
    case '5d-ago': return daysAgo(5)
    case '6d-ago': return daysAgo(6)
    case 'last-week-day': return daysAgo(7)
    case 'prev-week': return weeksAgo(1)
    case '2w-ago': return weeksAgo(2)
    case '3w-ago': return weeksAgo(3)
    case '4w-ago': return weeksAgo(4)
    case 'prev-month': return monthsAgo(1)
    case '2mo-ago': return monthsAgo(2)
    case '3mo-ago': return monthsAgo(3)
    case 'today':
      return { from: startOfDay(now).toISOString(), to: endOfDay(now).toISOString() }
    case 'today-so-far':
      return { from: startOfDay(now).toISOString(), to: now.toISOString() }
    case 'this-week':
      return {
        from: startOfWeek(now).toISOString(),
        to: new Date(startOfWeek(now).getTime() + 7 * 86_400_000 - 1).toISOString(),
      }
    case 'this-week-so-far':
      return { from: startOfWeek(now).toISOString(), to: now.toISOString() }
    case 'this-month':
      return {
        from: startOfMonth(now).toISOString(),
        to: new Date(now.getFullYear(), now.getMonth() + 1, 0, 23, 59, 59, 999).toISOString(),
      }
    case 'this-month-so-far':
      return { from: startOfMonth(now).toISOString(), to: now.toISOString() }
    default:
      return { from: new Date(nowMs - 15 * 60_000).toISOString(), to: now.toISOString() }
  }
}

function parseFilters(raw: string | null): FieldFilter[] {
  if (!raw) return []
  try {
    return JSON.parse(decodeURIComponent(raw))
  } catch {
    return []
  }
}

function serializeFilters(filters: FieldFilter[]): string {
  return encodeURIComponent(JSON.stringify(filters))
}

function clampIsoToRange(valueIso: string, minIso: string, maxIso: string): string {
  const value = new Date(valueIso).getTime()
  const min = new Date(minIso).getTime()
  const max = new Date(maxIso).getTime()
  const clamped = Math.min(Math.max(value, min), max)
  return new Date(clamped).toISOString()
}

function clampTimeRange(
  range: TimeRange,
  bounds?: { from: string; to: string }
): TimeRange {
  if (!bounds) return range
  const from = clampIsoToRange(range.from, bounds.from, bounds.to)
  const to = clampIsoToRange(range.to, bounds.from, bounds.to)
  if (new Date(from).getTime() > new Date(to).getTime()) {
    return { from: bounds.from, to: bounds.to, preset: 'custom' }
  }
  return { ...range, from, to }
}

export interface UseLogSearchParamsReturn {
  params: LogSearchParams
  aggregationRequest: AggregationRequest
  searchRequest: Omit<LogSearchRequest, 'searchAfter' | 'size'>
  setQuery: (query: string) => void
  setTimeRange: (range: TimeRange) => void
  setPreset: (preset: TimeRangePreset) => void
  toggleLevel: (level: string) => void
  addFieldFilter: (field: string, value: string) => void
  removeFieldFilter: (id: string) => void
  toggleFieldFilter: (id: string) => void
  negateFieldFilter: (id: string) => void
  setSortOrder: (order: 'asc' | 'desc') => void
  clearAll: () => void
  refresh: () => void
}

interface UseLogSearchParamsOptions {
  bounds?: { from: string; to: string }
}

export function useLogSearchParams(options?: UseLogSearchParamsOptions): UseLogSearchParamsReturn {
  const { serviceId = '' } = useParams<{ serviceId: string }>()
  const [searchParams, setSearchParams] = useSearchParams()
  const [refreshCounter, setRefreshCounter] = useState(0)

  const preset = (searchParams.get('preset') ?? '15m') as TimeRangePreset
  const isCustom = preset === 'custom'

  const customFrom = searchParams.get('from')
  const customTo = searchParams.get('to')

  const timeRange: TimeRange = useMemo(() => {
    void refreshCounter // force recompute on refresh
    if (isCustom) {
      const fallback = computeTimeRange('15m')
      return clampTimeRange({
        from: customFrom ?? fallback.from,
        to: customTo ?? fallback.to,
        preset: 'custom' as TimeRangePreset,
      }, options?.bounds)
    }
    const computed = computeTimeRange(preset)
    return clampTimeRange({ ...computed, preset }, options?.bounds)
  }, [isCustom, preset, customFrom, customTo, refreshCounter, options?.bounds])

  const query = searchParams.get('q') ?? ''
  const activeLevels = useMemo(() => {
    const raw = searchParams.get('level')
    return raw ? raw.split(',').filter(Boolean) : []
  }, [searchParams])
  const fieldFilters = useMemo(() => parseFilters(searchParams.get('filters')), [searchParams])
  const sortOrder = (searchParams.get('sort') ?? 'desc') as 'asc' | 'desc'

  const params: LogSearchParams = useMemo(() => ({
    serviceId,
    query,
    timeRange,
    activeLevels,
    fieldFilters,
    sortOrder,
  }), [serviceId, query, timeRange, activeLevels, fieldFilters, sortOrder])

  const enabledFilters = useMemo(() => {
    const result: Record<string, string> = {}
    for (const f of fieldFilters) {
      if (f.enabled && !f.negated) {
        result[f.field] = f.value
      }
    }
    return result
  }, [fieldFilters])

  const aggregationRequest: AggregationRequest = useMemo(() => ({
    serviceId,
    query: query || undefined,
    from: timeRange.from,
    to: timeRange.to,
    level: activeLevels.length === 1 ? activeLevels[0] : undefined,
    fieldFilters: Object.keys(enabledFilters).length > 0 ? enabledFilters : undefined,
  }), [serviceId, query, timeRange, activeLevels, enabledFilters])

  const searchRequest: Omit<LogSearchRequest, 'searchAfter' | 'size'> = useMemo(() => ({
    ...aggregationRequest,
    sortField: '@timestamp',
    sortOrder,
  }), [aggregationRequest, sortOrder])

  const updateParams = useCallback((updates: Record<string, string | null>) => {
    setSearchParams((prev) => {
      const next = new URLSearchParams(prev)
      for (const [key, val] of Object.entries(updates)) {
        if (val === null || val === '') {
          next.delete(key)
        } else {
          next.set(key, val)
        }
      }
      return next
    }, { replace: true })
  }, [setSearchParams])

  const setQuery = useCallback((q: string) => {
    updateParams({ q: q || null })
  }, [updateParams])

  const setTimeRange = useCallback((range: TimeRange) => {
    const bounded = clampTimeRange(range, options?.bounds)
    updateParams({
      from: bounded.preset === 'custom' ? bounded.from : null,
      to: bounded.preset === 'custom' ? bounded.to : null,
      preset: bounded.preset,
    })
  }, [options?.bounds, updateParams])

  const setPreset = useCallback((p: TimeRangePreset) => {
    updateParams({ preset: p, from: null, to: null })
  }, [updateParams])

  const toggleLevel = useCallback((level: string) => {
    const current = searchParams.get('level')?.split(',').filter(Boolean) ?? []
    const next = current.includes(level)
      ? current.filter((l) => l !== level)
      : [...current, level]
    updateParams({ level: next.length > 0 ? next.join(',') : null })
  }, [searchParams, updateParams])

  const addFieldFilter = useCallback((field: string, value: string) => {
    const id = `${field}:${value}`
    const existing = parseFilters(searchParams.get('filters'))
    if (existing.some((f) => f.id === id)) return
    const next = [...existing, { id, field, value, enabled: true, negated: false }]
    updateParams({ filters: serializeFilters(next) })
  }, [searchParams, updateParams])

  const removeFieldFilter = useCallback((id: string) => {
    const existing = parseFilters(searchParams.get('filters'))
    const next = existing.filter((f) => f.id !== id)
    updateParams({ filters: next.length > 0 ? serializeFilters(next) : null })
  }, [searchParams, updateParams])

  const toggleFieldFilter = useCallback((id: string) => {
    const existing = parseFilters(searchParams.get('filters'))
    const next = existing.map((f) => f.id === id ? { ...f, enabled: !f.enabled } : f)
    updateParams({ filters: serializeFilters(next) })
  }, [searchParams, updateParams])

  const negateFieldFilter = useCallback((id: string) => {
    const existing = parseFilters(searchParams.get('filters'))
    const next = existing.map((f) => f.id === id ? { ...f, negated: !f.negated } : f)
    updateParams({ filters: serializeFilters(next) })
  }, [searchParams, updateParams])

  const setSortOrder = useCallback((order: 'asc' | 'desc') => {
    updateParams({ sort: order === 'desc' ? null : order })
  }, [updateParams])

  const clearAll = useCallback(() => {
    updateParams({ q: null, level: null, filters: null })
  }, [updateParams])

  const refresh = useCallback(() => {
    setRefreshCounter((c) => c + 1)
  }, [])

  return {
    params,
    aggregationRequest,
    searchRequest,
    setQuery,
    setTimeRange,
    setPreset,
    toggleLevel,
    addFieldFilter,
    removeFieldFilter,
    toggleFieldFilter,
    negateFieldFilter,
    setSortOrder,
    clearAll,
    refresh,
  }
}
