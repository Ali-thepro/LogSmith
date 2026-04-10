import { useMemo, useCallback, useRef } from 'react'
import * as echarts from 'echarts/core'
import { BarChart } from 'echarts/charts'
import {
  GridComponent,
  TooltipComponent,
  DataZoomComponent,
  DataZoomSliderComponent,
  ToolboxComponent,
  LegendComponent,
} from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import ReactECharts from 'echarts-for-react'
import { BarChart3 } from 'lucide-react'
import { useTheme } from '@/hooks/use-theme'
import { LOG_LEVEL_COLORS, LOG_LEVEL_ORDER } from '@/types'
import type { LevelHistogramResponse } from '@/types'

echarts.use([
  BarChart,
  GridComponent,
  TooltipComponent,
  DataZoomComponent,
  DataZoomSliderComponent,
  ToolboxComponent,
  LegendComponent,
  CanvasRenderer,
])

interface LogHistogramProps {
  data: LevelHistogramResponse | null
  loading: boolean
  onZoomChange: (from: string, to: string) => void
  onResetZoom: () => void
}

export function LogHistogram({
  data,
  loading,
  onZoomChange,
  onResetZoom,
}: LogHistogramProps) {
  const chartRef = useRef<ReactECharts>(null)
  const { isDark } = useTheme()

  const option = useMemo(() => {
    if (!data || data.buckets.length === 0) {
      return null
    }

    // Group buckets by timestamp and level
    const byTimestamp: Record<string, Record<string, number>> = {}
    for (const bucket of data.buckets) {
      const ts = bucket.timestamp
      if (!byTimestamp[ts]) byTimestamp[ts] = {}
      byTimestamp[ts][bucket.level] = bucket.count
    }

    const timestamps = Object.keys(byTimestamp).sort()
    const xData = timestamps.map(ts => new Date(ts).getTime())

    // Create series for each level in order
    const series = LOG_LEVEL_ORDER.map(level => ({
      name: level,
      type: 'bar' as const,
      stack: 'total',
      data: timestamps.map(ts => byTimestamp[ts][level] ?? 0),
      itemStyle: { color: LOG_LEVEL_COLORS[level] || '#888' },
      barMaxWidth: 50,
      barMinWidth: 1,
      emphasis: { focus: 'series' as const },
    }))

    const formatTime = (value: number | string) => {
      if (typeof value === 'string') return value
      return new Date(value).toLocaleString('en-US', {
        month: 'short',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
      })
    }

    return {
      color: Object.values(LOG_LEVEL_COLORS),
      grid: { top: 10, right: 16, bottom: 55, left: 50, containLabel: true },
      xAxis: {
        type: 'time' as const,
        data: xData,
        axisLabel: { fontSize: 10, color: isDark ? '#888' : '#666' },
        axisLine: { lineStyle: { color: isDark ? '#333' : '#ddd' } },
        splitLine: { show: false },
      },
      yAxis: {
        type: 'value' as const,
        axisLabel: { fontSize: 10, color: isDark ? '#888' : '#666' },
        axisLine: { show: false },
        splitLine: { lineStyle: { color: isDark ? '#222' : '#eee' } },
      },
      tooltip: {
        trigger: 'axis' as const,
        axisPointer: { type: 'shadow' as const },
        backgroundColor: isDark ? 'rgba(30,30,30,0.95)' : 'rgba(255,255,255,0.95)',
        borderColor: isDark ? 'rgba(255,255,255,0.1)' : 'rgba(0,0,0,0.1)',
        textStyle: { fontSize: 11, color: isDark ? '#ddd' : '#333' },
        padding: [6, 10] as const,
        extraCssText: 'max-width: 200px; white-space: nowrap;',
        formatter: (params: any) => {
          if (!params || params.length === 0) return ''
          const timestamp = formatTime(params[0].value[0])
          const lines = [timestamp]
          for (const param of params) {
            if (param.value[1] > 0) {
              lines.push(
                `<span style="color: ${param.color};">● ${param.seriesName}: ${param.value[1]}</span>`
              )
            }
          }
          return lines.join('<br />')
        },
      },
      legend: {
        orient: 'horizontal' as const,
        left: 'center',
        bottom: 0,
        data: LOG_LEVEL_ORDER.filter(level => series.some(s => s.name === level)),
      },
      dataZoom: [
        {
          type: 'slider' as const,
          xAxisIndex: 0,
          start: 0,
          end: 100,
          height: 24,
          bottom: 10,
          left: 60,
          right: 60,
          showDetail: true,
          showDataShadow: true,
          brushSelect: true,
          filterMode: 'none' as const,
          borderColor: 'hsl(var(--border))',
          fillerColor: 'hsl(var(--primary) / 0.15)',
          backgroundColor: 'hsl(var(--muted) / 0.3)',
          handleStyle: {
            color: 'hsl(var(--background))',
            borderColor: 'hsl(var(--primary) / 0.5)',
          },
          dataBackground: {
            lineStyle: { color: 'hsl(var(--muted-foreground) / 0.3)', width: 0.5 },
            areaStyle: { color: 'hsl(var(--muted-foreground) / 0.2)', opacity: 0.2 },
          },
          selectedDataBackground: {
            lineStyle: { color: 'hsl(var(--primary) / 0.5)', width: 0.5 },
            areaStyle: { color: 'hsl(var(--primary) / 0.15)', opacity: 0.3 },
          },
          textStyle: {
            color: 'hsl(var(--muted-foreground))',
            fontSize: 10,
          },
          labelFormatter: (value: number) => formatTime(value),
        },
      ],
      toolbox: {
        show: true,
        orient: 'horizontal' as const,
        right: 10,
        top: 5,
        itemSize: 14,
        itemGap: 8,
        showTitle: true,
        iconStyle: {
          borderColor: 'hsl(var(--muted-foreground))',
          borderWidth: 1,
        },
        emphasis: {
          iconStyle: {
            borderColor: 'hsl(var(--primary))',
            borderWidth: 1.5,
          },
        },
        feature: {
          dataZoom: {
            yAxisIndex: false,
            xAxisIndex: 0,
            filterMode: 'none' as const,
            title: {
              zoom: 'Area select',
              back: 'Undo zoom',
            },
            brushStyle: {
              borderWidth: 1,
              color: 'hsl(var(--primary) / 0.1)',
              borderColor: 'hsl(var(--primary) / 0.4)',
            },
          },
          restore: {
            title: 'Reset to full range',
          },
        },
        tooltip: {
          show: true,
          position: 'bottom' as const,
        },
      },
      series,
    }
  }, [data, isDark])

  const onEvents = useMemo(
    () => ({
      datazoom: (params: any) => {
        const chartInstance = chartRef.current?.getEchartsInstance()
        if (!chartInstance || !data) return

        const dataZoomOpt = chartInstance.getOption().dataZoom[0]

        if (dataZoomOpt.start === 0 && dataZoomOpt.end === 100) {
          onResetZoom()
          return
        }

        const timestamps = [...new Set(data.buckets.map(b => b.timestamp))].sort()
        const startIdx = Math.floor((dataZoomOpt.start / 100) * (timestamps.length - 1))
        const endIdx = Math.ceil((dataZoomOpt.end / 100) * (timestamps.length - 1))

        const startTime = timestamps[startIdx]
        const endTime = timestamps[endIdx]

        onZoomChange(startTime, endTime)
      },
      restore: () => {
        onResetZoom()
      },
    }),
    [data, onZoomChange, onResetZoom]
  )

  if (loading) {
    return (
      <div className="h-[200px] w-full shrink-0 flex items-center justify-center border-b border-border">
        <p className="text-sm text-muted-foreground">Loading histogram...</p>
      </div>
    )
  }

  if (!data || data.buckets.length === 0 || !option) {
    return (
      <div className="h-[200px] w-full shrink-0 flex flex-col items-center justify-center gap-2 text-sm text-muted-foreground border-b border-border px-4">
        <BarChart3 className="h-8 w-8 text-muted-foreground/40" />
        <p className="text-sm">No histogram data available</p>
        <p className="text-xs text-muted-foreground/60">Try adjusting the time range or filters</p>
      </div>
    )
  }

  return (
    <div style={{ height: '200px' }} className="w-full shrink-0 border-b border-border">
      <ReactECharts
        ref={chartRef}
        option={option}
        style={{ height: '100%', width: '100%' }}
        opts={{ renderer: 'canvas' }}
        onEvents={onEvents}
        notMerge
      />
    </div>
  )
}
