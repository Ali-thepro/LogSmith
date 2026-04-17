import { useEffect, useMemo, useState } from 'react'
import * as echarts from 'echarts/core'
import { ScatterChart } from 'echarts/charts'
import {
  GridComponent,
  TooltipComponent,
} from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import ReactECharts from 'echarts-for-react'
import { useTheme } from '@/hooks/useTheme'
import { Skeleton } from '@/components/ui/skeleton'
import { Clock } from 'lucide-react'
import { getChartThemeColors } from '@/components/charts/chart-theme'
import { formatAxisTime } from '@/components/charts/chart-utils'
import { alertService } from '@/lib/api/services/alert.service'
import type { AlertRuleFire, NotificationStatus } from '@/types'

echarts.use([
  ScatterChart,
  GridComponent,
  TooltipComponent,
  CanvasRenderer,
])

interface AlertFireTimelineProps {
  ruleId: string
  days?: number
  height?: number
}

const STATUS_COLOR: Record<NotificationStatus, string> = {
  SUCCESS: '#3fb950',
  PARTIAL_FAILURE: '#d29922',
  FAILED: '#f85149',
}

export function AlertFireTimeline({ ruleId, days = 7, height = 180 }: AlertFireTimelineProps) {
  const { isDark } = useTheme()
  const [fires, setFires] = useState<AlertRuleFire[]>([])
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    let cancelled = false
    setLoading(true)

    async function load() {
      try {
        // Fetch a generous window of recent fires; backend returns newest first.
        const page = await alertService.getHistory(ruleId, 0, 200)
        if (cancelled) return
        const cutoff = Date.now() - days * 24 * 60 * 60 * 1000
        const filtered = page.content.filter(
          (f) => new Date(f.firedAt).getTime() >= cutoff
        )
        setFires(filtered)
      } catch {
        if (!cancelled) setFires([])
      } finally {
        if (!cancelled) setLoading(false)
      }
    }

    void load()
    return () => {
      cancelled = true
    }
  }, [ruleId, days])

  const { toMs, fromMs } = useMemo(() => {
    const now = Date.now()
    return { toMs: now, fromMs: now - days * 24 * 60 * 60 * 1000 }
  }, [days])

  const option = useMemo(() => {
    const colors = getChartThemeColors(isDark)

    const seriesData = fires.map((f) => ({
      value: [new Date(f.firedAt).getTime(), 1],
      itemStyle: {
        color: STATUS_COLOR[f.notificationStatus] ?? colors.textColor,
      },
      fire: f,
    }))

    return {
      grid: { top: 20, right: 20, bottom: 30, left: 40, containLabel: true },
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
        min: 0,
        max: 2,
        show: false,
      },
      tooltip: {
        trigger: 'item' as const,
        backgroundColor: colors.tooltipBg,
        borderColor: colors.tooltipBorder,
        textStyle: { fontSize: 11, color: colors.tooltipText },
        padding: [6, 10],
        formatter: (p: { data?: { fire?: AlertRuleFire; value: [number, number] } }) => {
          const f = p.data?.fire
          if (!f) return ''
          const time = formatAxisTime(p.data?.value[0] ?? 0)
          return `<div style="font-size:11px;line-height:1.6"><strong>${time}</strong><br/>Status: ${f.notificationStatus}<br/>Evaluated: ${f.evaluatedCount}</div>`
        },
      },
      series: [
        {
          type: 'scatter' as const,
          data: seriesData,
          symbolSize: 10,
        },
      ],
    }
  }, [fires, fromMs, toMs, isDark])

  if (loading) {
    return <Skeleton className="w-full" style={{ height }} />
  }

  if (fires.length === 0) {
    return (
      <div
        className="w-full flex flex-col items-center justify-center gap-2 text-sm text-muted-foreground"
        style={{ height }}
      >
        <Clock className="h-6 w-6 text-muted-foreground/40" />
        <p className="text-sm">No fires in the last {days} days</p>
      </div>
    )
  }

  return (
    <div style={{ height: height + 'px' }} className="w-full">
      <ReactECharts
        option={option}
        style={{ height: '100%', width: '100%' }}
        opts={{ renderer: 'canvas' }}
        notMerge
      />
    </div>
  )
}
