import { useMemo, useCallback } from 'react'
import { TimeSeriesBarChart } from '@/components/charts/TimeSeriesBarChart'
import { fillTimeSeriesGaps, parseIntervalToMs } from '@/components/charts/chart-utils'
import { LOG_LEVEL_COLORS, LOG_LEVEL_ORDER } from '@/types'
import type { LevelHistogramResponse } from '@/types'
import type { TimeSeriesInput } from '@/components/charts/chart-utils'
import type { TimeSeriesBarChartSeries } from '@/components/charts/TimeSeriesBarChart'

interface LogHistogramProps {
  data: LevelHistogramResponse | null
  loading: boolean
  fromMs: number
  toMs: number
  interval: string
  onZoomChange: (from: string, to: string) => void
  onResetZoom: () => void
}

export function LogHistogram({
  data, loading, fromMs, toMs, interval,
  onZoomChange, onResetZoom,
}: LogHistogramProps) {
  const chartSeries = useMemo((): TimeSeriesBarChartSeries[] => {
    if (!data || data.buckets.length === 0) return []
    const grouped: Record<string, { timestamp: number; value: number }[]> = {}
    for (const bucket of data.buckets) {
      if (!grouped[bucket.level]) grouped[bucket.level] = []
      grouped[bucket.level].push({
        timestamp: new Date(bucket.timestamp).getTime(),
        value: bucket.count,
      })
    }

    const intervalMs = parseIntervalToMs(interval)
    const seriesInput: TimeSeriesInput[] = LOG_LEVEL_ORDER
      .filter((level) => grouped[level])
      .map((level) => ({ name: level, data: grouped[level] }))

    const filled = fillTimeSeriesGaps(seriesInput, fromMs, toMs, intervalMs)

    return filled.map((s) => ({
      name: s.name,
      color: LOG_LEVEL_COLORS[s.name] ?? '#888',
      data: s.data,
    }))
  }, [data, fromMs, toMs, interval])

  const handleZoom = useCallback((from: number, to: number) => {
    onZoomChange(new Date(from).toISOString(), new Date(to).toISOString())
  }, [onZoomChange])

  return (
    <TimeSeriesBarChart
      series={chartSeries}
      fromMs={fromMs}
      toMs={toMs}
      height={280}
      loading={loading}
      emptyMessage={loading ? 'Loading histogram...' : 'No histogram data available'}
      onZoomChange={handleZoom}
      onResetZoom={onResetZoom}
    />
  )
}
