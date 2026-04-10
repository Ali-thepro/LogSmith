import { useState, useEffect, useMemo } from 'react'
import { Input } from '@/components/ui/input'
import { TimeRangePicker } from '@/components/logs/time-range/TimeRangePicker'
import { AutoRefreshPicker } from '@/components/logs/time-range/AutoRefreshPicker'
import { ServiceDrilldownCard } from '@/components/logs/drilldown/ServiceDrilldownCard'
import { Skeleton } from '@/components/ui/skeleton'
import { useAutoRefresh } from '@/hooks/logs/useAutoRefresh'
import { useLogSearchParams } from '@/hooks/logs/useLogSearchParams'
import { serviceService } from '@/lib/api/services/service.service'
import type { Service, TimeRange } from '@/types'

export function LogsLandingPage() {
  const [services, setServices] = useState<Service[]>([])
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')

  const {
    params, setTimeRange, refresh,
  } = useLogSearchParams()

  const autoRefresh = useAutoRefresh(refresh)

  useEffect(() => {
    /* eslint-disable react-hooks/set-state-in-effect -- standard data fetching pattern */
    setLoading(true)
    serviceService.getServices()
      .then((result) => {
        setServices(result)
        setLoading(false)
      })
      .catch(() => setLoading(false))
  }, [])

  const filtered = useMemo(() => {
    if (!search) return services
    const lower = search.toLowerCase()
    return services.filter((s) => s.name.toLowerCase().includes(lower))
  }, [services, search])

  const handleTimeRangeChange = (range: TimeRange) => {
    setTimeRange(range)
  }

  return (
    <div className="-m-6 flex flex-col" style={{ height: 'calc(100% + 48px)' }}>
      <div className="flex items-center gap-2 px-3 py-2 border-b border-border shrink-0">
        <span className="text-sm font-medium text-foreground shrink-0">Labels</span>
        <Input
          placeholder="Search services..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          className="h-8 text-sm max-w-xs"
        />
        <div className="ml-auto flex items-center gap-2">
          <TimeRangePicker
            timeRange={params.timeRange}
            onTimeRangeChange={handleTimeRangeChange}
          />
          <AutoRefreshPicker
            interval={autoRefresh.interval}
            onIntervalChange={autoRefresh.setInterval}
            isPaused={autoRefresh.isPaused}
          />
        </div>
      </div>

      <div className="flex-1 overflow-auto p-4">
        <div className="flex items-center gap-2 mb-3">
          <span className="text-sm font-medium text-foreground">service</span>
          <span className="text-xs text-muted-foreground">
            Showing {filtered.length} of {services.length}
          </span>
        </div>

        {loading ? (
          <div className="space-y-4">
            {Array.from({ length: 3 }).map((_, i) => (
              <Skeleton key={i} className="h-[140px] w-full rounded-lg" />
            ))}
          </div>
        ) : filtered.length === 0 ? (
          <div className="flex items-center justify-center py-16 text-sm text-muted-foreground">
            {services.length === 0 ? 'No services found' : 'No services match your search'}
          </div>
        ) : (
          <div className="space-y-3">
            {filtered.map((service) => (
              <ServiceDrilldownCard
                key={service.id}
                service={service}
                timeRange={params.timeRange}
              />
            ))}
          </div>
        )}
      </div>
    </div>
  )
}
