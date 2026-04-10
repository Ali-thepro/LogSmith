import { useMemo, useRef, useCallback } from 'react'
import * as echarts from 'echarts/core'
import { BarChart } from 'echarts/charts'
import {
  GridComponent,
  TooltipComponent,
  DataZoomComponent,
  ToolboxComponent,
  LegendComponent,
} from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import ReactECharts from 'echarts-for-react'
import { useTheme } from '@/hooks/useTheme'
import { Skeleton } from '@/components/ui/skeleton'
import { BarChart3 } from 'lucide-react'
import { getChartThemeColors } from './chart-theme'
import { formatAxisTime } from './chart-utils'

echarts.use([
  BarChart, GridComponent, TooltipComponent,
  DataZoomComponent, ToolboxComponent,
  LegendComponent, CanvasRenderer,
])

export interface TimeSeriesBarChartSeries {
  name: string
  color: string
  data: [number, number][]
}

export interface TimeSeriesBarChartProps {
  series: TimeSeriesBarChartSeries[]
  fromMs: number
  toMs: number
  height?: number
  loading?: boolean
  emptyMessage?: string
  emptySubMessage?: string
  onZoomChange?: (fromMs: number, toMs: number) => void
  onResetZoom?: () => void
}

export function TimeSeriesBarChart({
  series,
  fromMs,
  toMs,
  height = 380,
  loading = false,
  emptyMessage = 'No data available',
  emptySubMessage = 'Try adjusting the time range or filters',
  onZoomChange,
  onResetZoom,
}: TimeSeriesBarChartProps) {
  const { isDark } = useTheme()
  const chartRef = useRef<ReactECharts>(null)
  const zoomTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null)

  const hasData = series.length > 0 && series.some((s) => s.data.length > 0)

  const option = useMemo(() => {
    if (!hasData) {
      return {
        grid: { top: 30, right: 20, bottom: 80, left: 50, containLabel: true },
        xAxis: { type: 'time' as const },
        yAxis: { type: 'value' as const },
        series: [],
      }
    }

    const colors = getChartThemeColors(isDark)

    return {
      grid: {
        top: 30,
        right: 20,
        bottom: 30,
        left: 50,
        containLabel: true,
      },
      xAxis: {
        type: 'time' as const,
        min: fromMs,
        max: toMs,
        axisLabel: { color: colors.textColor, fontSize: 10 },
        axisLine: { lineStyle: { color: colors.lineColor } },
        splitLine: { show: false },
      },
      yAxis: {
        type: 'value' as const,
        minInterval: 1,
        axisLabel: { color: colors.textColor, fontSize: 10 },
        axisLine: { show: false },
        splitLine: { lineStyle: { color: colors.lineColor } },
      },
      tooltip: {
        trigger: 'axis' as const,
        axisPointer: { type: 'shadow' as const },
        backgroundColor: colors.tooltipBg,
        borderColor: colors.tooltipBorder,
        textStyle: { fontSize: 11, color: colors.tooltipText },
        padding: [6, 10],
        extraCssText: 'max-width: 200px; white-space: nowrap;',
        formatter: (params: Array<{ seriesName: string; value: [number, number]; color: string }>) => {
          if (!Array.isArray(params) || params.length === 0) return ''
          const time = formatAxisTime(params[0].value[0])
          const lines = params
            .filter((p) => p.value[1] > 0)
            .map((p) => `<span style="display:inline-block;width:8px;height:8px;border-radius:50%;background:${p.color};margin-right:4px;"></span>${p.seriesName}: ${p.value[1]}`)
            .join('<br/>')
          return `<div style="font-size:11px;line-height:1.6"><strong>${time}</strong><br/>${lines}</div>`
        },
      },
      dataZoom: [
        {
          // Keep zoom state for toolbox area-select without showing the bottom slider UI.
          type: 'inside' as const,
          xAxisIndex: 0,
          filterMode: 'none' as const,
          start: 0,
          end: 100,
        },
      ],
      toolbox: {
        show: true,
        orient: 'horizontal' as const,
        right: 10,
        top: 4,
        itemSize: 14,
        itemGap: 10,
        showTitle: true,
        iconStyle: { borderColor: colors.toolboxColor, borderWidth: 1 },
        emphasis: {
          iconStyle: { borderColor: colors.toolboxEmphasis, borderWidth: 1.5 },
        },
        feature: {
          dataZoom: {
            yAxisIndex: false as const,
            xAxisIndex: 0,
            filterMode: 'none' as const,
            title: { zoom: 'Area select', back: 'Undo zoom' },
            brushStyle: {
              borderWidth: 1,
              color: colors.brushFill,
              borderColor: colors.brushBorder,
            },
          },
          restore: { title: 'Reset to full range' },
        },
        tooltip: { show: true, position: 'bottom' as const },
      },
      series: series.map((s) => ({
        name: s.name,
        type: 'bar' as const,
        stack: 'total',
        data: s.data,
        itemStyle: { color: s.color },
        barMaxWidth: 50,
        barMinWidth: 1,
        emphasis: { focus: 'series' as const },
      })),
    }
  }, [hasData, series, fromMs, toMs, isDark])

  const handleDataZoom = useCallback((event?: {
    batch?: Array<{ startValue?: number; endValue?: number }>
  }) => {
    if (zoomTimerRef.current) clearTimeout(zoomTimerRef.current)
    zoomTimerRef.current = setTimeout(() => {
      const eventZoom = event?.batch?.[0]
      if (eventZoom && eventZoom.startValue !== undefined && eventZoom.endValue !== undefined) {
        onZoomChange?.(eventZoom.startValue, eventZoom.endValue)
        return
      }

      const instance = chartRef.current?.getEchartsInstance()
      if (!instance) return

      const opt = instance.getOption() as {
        dataZoom?: Array<{ startValue?: number; endValue?: number }>
      }
      const zoom = opt.dataZoom?.[0]
      if (!zoom) return

      if (zoom.startValue !== undefined && zoom.startValue !== null
        && zoom.endValue !== undefined && zoom.endValue !== null) {
        onZoomChange?.(zoom.startValue, zoom.endValue)
      }
    }, 300)
  }, [onZoomChange])

  const onEvents = useMemo(() => ({
    datazoom: handleDataZoom,
    restore: () => onResetZoom?.(),
  }), [handleDataZoom, onResetZoom])

  if (loading && !hasData) {
    return <Skeleton className="w-full shrink-0" style={{ height }} />
  }

  if (!hasData) {
    return (
      <div
        className="w-full shrink-0 flex flex-col items-center justify-center gap-2 text-sm text-muted-foreground border-b border-border px-4"
        style={{ height }}
      >
        <BarChart3 className="h-8 w-8 text-muted-foreground/40" />
        <p className="text-sm">{emptyMessage}</p>
        <p className="text-xs text-muted-foreground/60">{emptySubMessage}</p>
      </div>
    )
  }

  return (
    <div style={{ height: height + 'px' }} className="w-full shrink-0 border-b border-border">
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
